package com.foodshare.demand;

import com.foodshare.audit.AuditService;
import com.foodshare.booking.MealBooking;
import com.foodshare.booking.MealBookingRepository;
import com.foodshare.canteen.Canteen;
import com.foodshare.common.BusinessException;
import com.foodshare.menu.MealType;
import com.foodshare.menu.MealTypeRepository;
import com.foodshare.preparation.FoodConsumption;
import com.foodshare.preparation.FoodConsumptionRepository;
import com.foodshare.student.StudentProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class DemandEngineService {
    private final DemandPredictionRepository predictionRepository;
    private final MealBookingRepository bookingRepository;
    private final StudentProfileRepository studentRepository;
    private final MealTypeRepository mealTypeRepository;
    private final FoodConsumptionRepository consumptionRepository;
    private final AuditService auditService;

    public DemandEngineService(DemandPredictionRepository predictionRepository,
                               MealBookingRepository bookingRepository,
                               StudentProfileRepository studentRepository,
                               MealTypeRepository mealTypeRepository,
                               FoodConsumptionRepository consumptionRepository,
                               AuditService auditService) {
        this.predictionRepository = predictionRepository;
        this.bookingRepository = bookingRepository;
        this.studentRepository = studentRepository;
        this.mealTypeRepository = mealTypeRepository;
        this.consumptionRepository = consumptionRepository;
        this.auditService = auditService;
    }

    public record DemandEstimateDto(
            Long id,
            LocalDate mealDate,
            String mealTypeCode,
            String mealTypeName,
            int totalStudents,
            int confirmedHaving,
            int confirmedNotHaving,
            int noResponseCount,
            BigDecimal nonResponderRate,
            int estimatedAdditionalDemand,
            int totalEstimatedDemand,
            BigDecimal bufferPercent,
            int suggestedPreparationQty,
            Integer overriddenQty,
            String overrideReason,
            BigDecimal confidenceScore,
            String formulaExplanation,
            double historicalAvgServed
    ) {}

    @Transactional
    public DemandEstimateDto calculateAndSave(Canteen canteen, LocalDate mealDate, String mealTypeCode,
                                              BigDecimal customBufferPercent, BigDecimal customNonResponderRate,
                                              Long actorUserId) {
        MealType mt = mealTypeRepository.findByCodeIgnoreCase(mealTypeCode.trim())
                .orElseThrow(() -> new BusinessException("Invalid meal type: " + mealTypeCode, HttpStatus.BAD_REQUEST));

        int totalStudents = (int) studentRepository.countByCollegeIdAndActiveTrue(canteen.getCollegeId());
        List<MealBooking> bookings = bookingRepository.findByCollegeIdAndMealDateAndMealTypeId(
                canteen.getCollegeId(), mealDate, mt.getId());

        int confirmedHaving = (int) bookings.stream().filter(b -> "HAVING".equals(b.getStatus())).count();
        int confirmedNotHaving = (int) bookings.stream().filter(b -> "NOT_HAVING".equals(b.getStatus())).count();
        int noResponse = Math.max(0, totalStudents - (confirmedHaving + confirmedNotHaving));

        BigDecimal rate = customNonResponderRate != null ? customNonResponderRate : canteen.getDefaultNonResponderRate();
        BigDecimal buffer = customBufferPercent != null ? customBufferPercent : canteen.getDefaultBufferPercent();

        int estimatedAdditional = (int) Math.round(noResponse * rate.doubleValue());
        int totalEstimated = confirmedHaving + estimatedAdditional;
        int suggestedPrep = (int) Math.ceil(totalEstimated * (1.0 + buffer.doubleValue() / 100.0));

        double responseRate = totalStudents == 0 ? 0.0 : (double) (confirmedHaving + confirmedNotHaving) / totalStudents;
        BigDecimal confidence = BigDecimal.valueOf(Math.min(0.98, 0.55 + responseRate * 0.43))
                .setScale(2, RoundingMode.HALF_UP);

        String explanation = String.format(
                "%d + (%d × %.2f) = %d estimated; +%s%% buffer = %d suggested meals",
                confirmedHaving, noResponse, rate.doubleValue(), totalEstimated,
                buffer.stripTrailingZeros().toPlainString(), suggestedPrep);

        DemandPrediction prediction = predictionRepository
                .findByCanteenIdAndMealDateAndMealTypeId(canteen.getId(), mealDate, mt.getId())
                .orElseGet(DemandPrediction::new);
        prediction.setCollegeId(canteen.getCollegeId());
        prediction.setCanteenId(canteen.getId());
        prediction.setMealDate(mealDate);
        prediction.setMealTypeId(mt.getId());
        prediction.setTotalStudents(totalStudents);
        prediction.setConfirmedHaving(confirmedHaving);
        prediction.setConfirmedNotHaving(confirmedNotHaving);
        prediction.setNoResponseCount(noResponse);
        prediction.setNonResponderParticipationRate(rate);
        prediction.setEstimatedAdditionalDemand(estimatedAdditional);
        prediction.setTotalEstimatedDemand(totalEstimated);
        prediction.setBufferPercent(buffer);
        prediction.setSuggestedPreparationQty(suggestedPrep);
        prediction.setConfidenceScore(confidence);
        prediction.setFormulaExplanation(explanation);
        prediction.setCreatedBy(actorUserId);

        DemandPrediction saved = predictionRepository.save(prediction);
        double histAvg = computeHistoricalAverageServed(canteen.getCollegeId(), mt.getId(), mealDate);

        return new DemandEstimateDto(
                saved.getId(), mealDate, mt.getCode(), mt.getDisplayName(),
                totalStudents, confirmedHaving, confirmedNotHaving, noResponse,
                rate, estimatedAdditional, totalEstimated, buffer, suggestedPrep,
                saved.getOverriddenQty(), saved.getOverrideReason(),
                confidence, explanation, histAvg
        );
    }

    @Transactional
    public DemandEstimateDto overridePrediction(Long predictionId, Integer overriddenQty, String reason,
                                                  Long userId, String actorEmail, Long collegeId) {
        if (overriddenQty == null || overriddenQty < 0) {
            throw new BusinessException("Overridden quantity must be non-negative", HttpStatus.BAD_REQUEST);
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("Mandatory reason is required to override suggested preparation quantity",
                    HttpStatus.BAD_REQUEST);
        }
        DemandPrediction dp = predictionRepository.findById(predictionId)
                .orElseThrow(() -> new BusinessException("Prediction not found", HttpStatus.NOT_FOUND));
        if (!dp.getCollegeId().equals(collegeId)) {
            throw new BusinessException("Forbidden", HttpStatus.FORBIDDEN);
        }
        dp.setOverriddenQty(overriddenQty);
        dp.setOverrideReason(reason.trim());
        predictionRepository.save(dp);

        auditService.record(collegeId, userId, actorEmail,
                "OVERRIDE_DEMAND_PREDICTION", "DEMAND_PREDICTION", String.valueOf(dp.getId()),
                "Suggested=" + dp.getSuggestedPreparationQty() + ", Overridden=" + overriddenQty + ", Reason=" + reason);

        MealType mt = mealTypeRepository.findById(dp.getMealTypeId()).orElse(null);
        double histAvg = computeHistoricalAverageServed(dp.getCollegeId(), dp.getMealTypeId(), dp.getMealDate());
        return new DemandEstimateDto(
                dp.getId(), dp.getMealDate(),
                mt != null ? mt.getCode() : "", mt != null ? mt.getDisplayName() : "",
                dp.getTotalStudents(), dp.getConfirmedHaving(), dp.getConfirmedNotHaving(), dp.getNoResponseCount(),
                dp.getNonResponderParticipationRate(), dp.getEstimatedAdditionalDemand(),
                dp.getTotalEstimatedDemand(), dp.getBufferPercent(), dp.getSuggestedPreparationQty(),
                dp.getOverriddenQty(), dp.getOverrideReason(),
                dp.getConfidenceScore(), dp.getFormulaExplanation(), histAvg
        );
    }

    private double computeHistoricalAverageServed(Long collegeId, Long mealTypeId, LocalDate refDate) {
        List<FoodConsumption> past = consumptionRepository.findByCollegeIdAndMealDateBetween(
                        collegeId, refDate.minusDays(30), refDate.minusDays(1))
                .stream()
                .filter(c -> c.getMealTypeId().equals(mealTypeId))
                .toList();
        if (past.isEmpty()) return 0.0;
        return Math.round(past.stream().mapToInt(FoodConsumption::getMealsServed).average().orElse(0.0) * 10.0) / 10.0;
    }
}
