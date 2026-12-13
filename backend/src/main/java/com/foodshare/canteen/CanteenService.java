package com.foodshare.canteen;

import com.foodshare.audit.AuditService;
import com.foodshare.booking.MealBooking;
import com.foodshare.booking.MealBookingRepository;
import com.foodshare.common.BusinessException;
import com.foodshare.common.TimeProvider;
import com.foodshare.demand.DemandEngineService;
import com.foodshare.hostel.Hostel;
import com.foodshare.hostel.HostelRepository;
import com.foodshare.inventory.FoodInventory;
import com.foodshare.inventory.FoodInventoryRepository;
import com.foodshare.menu.*;
import com.foodshare.preparation.*;
import com.foodshare.student.StudentProfileRepository;
import com.foodshare.warden.HostelMealSummary;
import com.foodshare.warden.HostelMealSummaryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CanteenService {
    private final CanteenAssignmentRepository assignmentRepository;
    private final CanteenRepository canteenRepository;
    private final MealTypeRepository mealTypeRepository;
    private final HostelRepository hostelRepository;
    private final StudentProfileRepository studentRepository;
    private final MealBookingRepository bookingRepository;
    private final HostelMealSummaryRepository summaryRepository;
    private final DemandEngineService demandEngineService;
    private final DailyMenuRepository dailyMenuRepository;
    private final FoodPreparationRepository preparationRepository;
    private final FoodConsumptionRepository consumptionRepository;
    private final FoodInventoryRepository inventoryRepository;
    private final AuditService auditService;
    private final TimeProvider timeProvider;

    public CanteenService(CanteenAssignmentRepository assignmentRepository,
                          CanteenRepository canteenRepository,
                          MealTypeRepository mealTypeRepository,
                          HostelRepository hostelRepository,
                          StudentProfileRepository studentRepository,
                          MealBookingRepository bookingRepository,
                          HostelMealSummaryRepository summaryRepository,
                          DemandEngineService demandEngineService,
                          DailyMenuRepository dailyMenuRepository,
                          FoodPreparationRepository preparationRepository,
                          FoodConsumptionRepository consumptionRepository,
                          FoodInventoryRepository inventoryRepository,
                          AuditService auditService,
                          TimeProvider timeProvider) {
        this.assignmentRepository = assignmentRepository;
        this.canteenRepository = canteenRepository;
        this.mealTypeRepository = mealTypeRepository;
        this.hostelRepository = hostelRepository;
        this.studentRepository = studentRepository;
        this.bookingRepository = bookingRepository;
        this.summaryRepository = summaryRepository;
        this.demandEngineService = demandEngineService;
        this.dailyMenuRepository = dailyMenuRepository;
        this.preparationRepository = preparationRepository;
        this.consumptionRepository = consumptionRepository;
        this.inventoryRepository = inventoryRepository;
        this.auditService = auditService;
        this.timeProvider = timeProvider;
    }

    @Transactional
    public CanteenDtos.CanteenDashboardDto getDashboard(Long userId, LocalDate date, long activeSurplusCount) {
        Canteen canteen = resolveAssignedCanteen(userId);
        LocalDate target = date != null ? date : timeProvider.today();

        List<MealType> mealTypes = mealTypeRepository.findAllByOrderBySortOrderAsc();
        List<DemandEngineService.DemandEstimateDto> estimates = new ArrayList<>();
        for (MealType mt : mealTypes) {
            estimates.add(demandEngineService.calculateAndSave(
                    canteen, target, mt.getCode(), null, null, userId));
        }

        int confirmed = estimates.stream().mapToInt(DemandEngineService.DemandEstimateDto::confirmedHaving).sum();
        int estimated = estimates.stream().mapToInt(DemandEngineService.DemandEstimateDto::totalEstimatedDemand).sum();
        int suggested = estimates.stream()
                .mapToInt(e -> e.overriddenQty() != null ? e.overriddenQty() : e.suggestedPreparationQty()).sum();

        List<FoodPreparation> preps = preparationRepository.findByCanteenIdAndMealDateOrderByPreparedAtDesc(canteen.getId(), target);
        List<FoodConsumption> cons = consumptionRepository.findByCanteenIdAndMealDateOrderByRecordedAtDesc(canteen.getId(), target);

        int actualPrepared = preps.stream().mapToInt(FoodPreparation::getActualPreparedQty).sum();
        int served = cons.stream().mapToInt(FoodConsumption::getMealsServed).sum();
        int remaining = cons.stream().mapToInt(FoodConsumption::getMealsRemaining).sum();

        return new CanteenDtos.CanteenDashboardDto(
                canteen.getId(), canteen.getName(), target,
                confirmed, estimated, suggested, actualPrepared, served, remaining,
                activeSurplusCount, estimates
        );
    }

    @Transactional(readOnly = true)
    public List<CanteenDtos.HostelDemandRow> getHostelWiseDemand(Long userId, LocalDate date, String mealTypeCode) {
        Canteen canteen = resolveAssignedCanteen(userId);
        LocalDate target = date != null ? date : timeProvider.today();
        List<Hostel> hostels = hostelRepository.findByCollegeIdAndActiveTrue(canteen.getCollegeId());
        List<MealType> mealTypes = mealTypeCode != null && !mealTypeCode.isBlank()
                ? List.of(getMealType(mealTypeCode))
                : mealTypeRepository.findAllByOrderBySortOrderAsc();

        Map<String, HostelMealSummary> summaryMap = new HashMap<>();
        for (MealType mt : mealTypes) {
            summaryRepository.findByCollegeIdAndMealDateAndMealTypeId(canteen.getCollegeId(), target, mt.getId())
                    .forEach(s -> summaryMap.put(s.getHostelId() + "_" + s.getMealTypeId(), s));
        }

        List<MealBooking> allBookings = bookingRepository.findByCollegeIdAndMealDate(canteen.getCollegeId(), target);
        List<CanteenDtos.HostelDemandRow> rows = new ArrayList<>();
        for (Hostel h : hostels) {
            int total = (int) studentRepository.countByHostelIdAndActiveTrue(h.getId());
            for (MealType mt : mealTypes) {
                HostelMealSummary s = summaryMap.get(h.getId() + "_" + mt.getId());
                if (s != null) {
                    rows.add(new CanteenDtos.HostelDemandRow(
                            h.getId(), h.getName(), mt.getCode(),
                            s.getTotalStudents(), s.getHavingCount(), s.getNotHavingCount(),
                            s.getNoResponseCount(), s.getStatus(), s.getSubmittedAt()));
                } else {
                    List<MealBooking> hb = allBookings.stream()
                            .filter(b -> b.getHostelId().equals(h.getId()) && b.getMealTypeId().equals(mt.getId()))
                            .toList();
                    int having = (int) hb.stream().filter(b -> "HAVING".equals(b.getStatus())).count();
                    int notHaving = (int) hb.stream().filter(b -> "NOT_HAVING".equals(b.getStatus())).count();
                    rows.add(new CanteenDtos.HostelDemandRow(
                            h.getId(), h.getName(), mt.getCode(),
                            total, having, notHaving, Math.max(0, total - having - notHaving),
                            "LIVE", null));
                }
            }
        }
        return rows;
    }

    @Transactional
    public DemandEngineService.DemandEstimateDto estimateDemand(Long userId, CanteenDtos.EstimateRequest req) {
        Canteen canteen = resolveAssignedCanteen(userId);
        return demandEngineService.calculateAndSave(
                canteen, req.mealDate(), req.mealTypeCode(),
                req.bufferPercent(), req.nonResponderRate(), userId);
    }

    @Transactional
    public DemandEngineService.DemandEstimateDto overridePrediction(
            Long userId, String email, Long predictionId, CanteenDtos.OverridePredictionRequest req) {
        Canteen canteen = resolveAssignedCanteen(userId);
        return demandEngineService.overridePrediction(
                predictionId, req.overriddenQty(), req.reason(), userId, email, canteen.getCollegeId());
    }

    @Transactional
    public CanteenDtos.MenuView saveMenu(Long userId, String email, CanteenDtos.SaveMenuRequest req) {
        Canteen canteen = resolveAssignedCanteen(userId);
        MealType mt = getMealType(req.mealTypeCode());
        DailyMenu menu = dailyMenuRepository
                .findByCanteenIdAndMenuDateAndMealTypeId(canteen.getId(), req.menuDate(), mt.getId())
                .orElseGet(DailyMenu::new);
        menu.setCollegeId(canteen.getCollegeId());
        menu.setCanteenId(canteen.getId());
        menu.setMenuDate(req.menuDate());
        menu.setMealTypeId(mt.getId());
        menu.setTitle(req.title());
        menu.setNotes(req.notes());
        menu.setPublished(req.published());
        menu.setCreatedBy(userId);
        menu.getItems().clear();
        if (req.items() != null) {
            for (CanteenDtos.MenuItemInput item : req.items()) {
                MenuItem mi = new MenuItem();
                mi.setDailyMenu(menu);
                mi.setItemName(item.itemName().trim());
                mi.setCategory(item.category() != null ? item.category() : "MAIN");
                mi.setDietaryInfo(item.dietaryInfo() != null ? item.dietaryInfo() : "VEG");
                mi.setAllergens(item.allergens());
                mi.setCalories(item.calories());
                mi.setAvailable(item.available());
                menu.getItems().add(mi);
            }
        }
        DailyMenu saved = dailyMenuRepository.save(menu);
        auditService.record(canteen.getCollegeId(), userId, email,
                "SAVE_MENU", "DAILY_MENU", String.valueOf(saved.getId()),
                req.menuDate() + " " + mt.getCode() + " (" + saved.getItems().size() + " items)");
        return toMenuView(saved, mt);
    }

    @Transactional(readOnly = true)
    public List<CanteenDtos.MenuView> getMenus(Long userId, LocalDate start, LocalDate end) {
        Canteen canteen = resolveAssignedCanteen(userId);
        Map<Long, MealType> mtMap = mealTypeRepository.findAll().stream()
                .collect(Collectors.toMap(MealType::getId, m -> m));
        return dailyMenuRepository.findByCollegeIdAndMenuDateBetweenOrderByMenuDateAscMealTypeIdAsc(
                canteen.getCollegeId(), start, end).stream()
                .map(m -> toMenuView(m, mtMap.get(m.getMealTypeId())))
                .toList();
    }

    @Transactional
    public CanteenDtos.PreparationView recordPreparation(Long userId, String email,
                                                         CanteenDtos.RecordPreparationRequest req) {
        Canteen canteen = resolveAssignedCanteen(userId);
        MealType mt = getMealType(req.mealTypeCode());
        FoodPreparation prep = new FoodPreparation();
        prep.setCollegeId(canteen.getCollegeId());
        prep.setCanteenId(canteen.getId());
        prep.setMealDate(req.mealDate());
        prep.setMealTypeId(mt.getId());
        prep.setMealName(req.mealName().trim());
        prep.setMenuSummary(req.menuSummary());
        prep.setPlannedQty(req.plannedQty());
        prep.setActualPreparedQty(req.actualPreparedQty());
        prep.setPreparedAt(Instant.now());
        prep.setKitchenLocation(req.kitchenLocation().trim());
        prep.setResponsibleStaff(req.responsibleStaff().trim());
        prep.setRecordedBy(userId);
        FoodPreparation saved = preparationRepository.save(prep);

        auditService.record(canteen.getCollegeId(), userId, email,
                "RECORD_PREPARATION", "FOOD_PREPARATION", String.valueOf(saved.getId()),
                req.mealName() + " planned=" + req.plannedQty() + " actual=" + req.actualPreparedQty());
        return toPrepView(saved, mt);
    }

    @Transactional(readOnly = true)
    public List<CanteenDtos.PreparationView> listPreparations(Long userId) {
        Canteen canteen = resolveAssignedCanteen(userId);
        Map<Long, MealType> mtMap = mealTypeRepository.findAll().stream()
                .collect(Collectors.toMap(MealType::getId, m -> m));
        return preparationRepository.findByCanteenIdOrderByMealDateDescPreparedAtDesc(canteen.getId())
                .stream().map(p -> toPrepView(p, mtMap.get(p.getMealTypeId()))).toList();
    }

    @Transactional
    public CanteenDtos.ConsumptionView recordConsumption(Long userId, String email,
                                                         CanteenDtos.RecordConsumptionRequest req) {
        Canteen canteen = resolveAssignedCanteen(userId);
        FoodPreparation prep = preparationRepository.findById(req.preparationId())
                .orElseThrow(() -> new BusinessException("Preparation record not found", HttpStatus.NOT_FOUND));
        if (!prep.getCanteenId().equals(canteen.getId())) {
            throw new BusinessException("Forbidden", HttpStatus.FORBIDDEN);
        }
        if (req.mealsServed() > prep.getActualPreparedQty()) {
            throw new BusinessException(
                    "Meals served (" + req.mealsServed() + ") cannot exceed actual prepared quantity ("
                            + prep.getActualPreparedQty() + ")", HttpStatus.BAD_REQUEST);
        }
        int remaining = prep.getActualPreparedQty() - req.mealsServed();

        FoodConsumption cons = new FoodConsumption();
        cons.setCollegeId(canteen.getCollegeId());
        cons.setCanteenId(canteen.getId());
        cons.setPreparationId(prep.getId());
        cons.setMealDate(prep.getMealDate());
        cons.setMealTypeId(prep.getMealTypeId());
        cons.setMealsServed(req.mealsServed());
        cons.setMealsRemaining(remaining);
        cons.setActualConsumptionNotes(req.notes());
        cons.setRecordedBy(userId);
        FoodConsumption saved = consumptionRepository.save(cons);

        auditService.record(canteen.getCollegeId(), userId, email,
                "RECORD_CONSUMPTION", "FOOD_CONSUMPTION", String.valueOf(saved.getId()),
                "served=" + req.mealsServed() + " remaining=" + remaining);

        MealType mt = mealTypeRepository.findById(prep.getMealTypeId()).orElse(null);
        return new CanteenDtos.ConsumptionView(
                saved.getId(), prep.getId(), saved.getMealDate(),
                mt != null ? mt.getCode() : "", prep.getActualPreparedQty(),
                saved.getMealsServed(), saved.getMealsRemaining(),
                saved.getActualConsumptionNotes(), saved.getRecordedAt());
    }

    @Transactional(readOnly = true)
    public List<CanteenDtos.ConsumptionView> listConsumptions(Long userId) {
        Canteen canteen = resolveAssignedCanteen(userId);
        Map<Long, MealType> mtMap = mealTypeRepository.findAll().stream()
                .collect(Collectors.toMap(MealType::getId, m -> m));
        Map<Long, FoodPreparation> prepMap = preparationRepository.findByCanteenIdOrderByMealDateDescPreparedAtDesc(canteen.getId())
                .stream().collect(Collectors.toMap(FoodPreparation::getId, p -> p));
        return consumptionRepository.findByCanteenIdOrderByMealDateDescRecordedAtDesc(canteen.getId())
                .stream().map(c -> {
                    FoodPreparation p = prepMap.get(c.getPreparationId());
                    MealType mt = mtMap.get(c.getMealTypeId());
                    return new CanteenDtos.ConsumptionView(
                            c.getId(), c.getPreparationId(), c.getMealDate(),
                            mt != null ? mt.getCode() : "",
                            p != null ? p.getActualPreparedQty() : c.getMealsServed() + c.getMealsRemaining(),
                            c.getMealsServed(), c.getMealsRemaining(),
                            c.getActualConsumptionNotes(), c.getRecordedAt());
                }).toList();
    }

    @Transactional(readOnly = true)
    public List<FoodInventory> listInventory(Long userId) {
        Canteen canteen = resolveAssignedCanteen(userId);
        return inventoryRepository.findByCanteenIdOrderByItemNameAsc(canteen.getId());
    }

    @Transactional
    public FoodInventory upsertInventory(Long userId, CanteenDtos.InventoryItemRequest req) {
        Canteen canteen = resolveAssignedCanteen(userId);
        FoodInventory item = req.id() != null
                ? inventoryRepository.findById(req.id())
                    .filter(i -> i.getCanteenId().equals(canteen.getId()))
                    .orElseThrow(() -> new BusinessException("Inventory item not found", HttpStatus.NOT_FOUND))
                : new FoodInventory();
        item.setCollegeId(canteen.getCollegeId());
        item.setCanteenId(canteen.getId());
        item.setItemName(req.itemName().trim());
        item.setCategory(req.category().trim());
        item.setQuantity(req.quantity());
        item.setUnit(req.unit().trim());
        item.setReorderLevel(req.reorderLevel());
        item.setLastUpdated(Instant.now());
        return inventoryRepository.save(item);
    }

    @Transactional
    public Canteen updateSettings(Long userId, String email, CanteenDtos.UpdateSettingsRequest req) {
        Canteen canteen = resolveAssignedCanteen(userId);
        canteen.setDefaultBufferPercent(req.defaultBufferPercent());
        canteen.setDefaultNonResponderRate(req.defaultNonResponderRate());
        Canteen saved = canteenRepository.save(canteen);
        auditService.record(canteen.getCollegeId(), userId, email,
                "UPDATE_CANTEEN_SETTINGS", "CANTEEN", String.valueOf(canteen.getId()),
                "buffer=" + req.defaultBufferPercent() + "%, nonResponderRate=" + req.defaultNonResponderRate());
        return saved;
    }

    public Canteen resolveAssignedCanteen(Long userId) {
        List<CanteenAssignment> list = assignmentRepository.findByUserIdAndActiveTrue(userId);
        if (list.isEmpty()) {
            throw new BusinessException("No canteen assigned to this manager", HttpStatus.FORBIDDEN);
        }
        return canteenRepository.findById(list.get(0).getCanteenId())
                .orElseThrow(() -> new BusinessException("Canteen not found", HttpStatus.NOT_FOUND));
    }

    private MealType getMealType(String code) {
        return mealTypeRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new BusinessException("Invalid meal type: " + code, HttpStatus.BAD_REQUEST));
    }

    private CanteenDtos.MenuView toMenuView(DailyMenu m, MealType mt) {
        return new CanteenDtos.MenuView(
                m.getId(), m.getMenuDate(),
                mt != null ? mt.getCode() : "", mt != null ? mt.getDisplayName() : "",
                m.getTitle(), m.getNotes(), m.isPublished(),
                m.getItems().stream().map(i -> new CanteenDtos.MenuItemView(
                        i.getId(), i.getItemName(), i.getCategory(), i.getDietaryInfo(),
                        i.getAllergens(), i.getCalories(), i.isAvailable())).toList()
        );
    }

    private CanteenDtos.PreparationView toPrepView(FoodPreparation p, MealType mt) {
        return new CanteenDtos.PreparationView(
                p.getId(), p.getMealDate(),
                mt != null ? mt.getCode() : "", p.getMealName(), p.getMenuSummary(),
                p.getPlannedQty(), p.getActualPreparedQty(), p.getPreparedAt(),
                p.getKitchenLocation(), p.getResponsibleStaff());
    }
}
