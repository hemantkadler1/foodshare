-- FOODSHARE Reference Data (Roles & Meal Types)

INSERT INTO roles (name, description) VALUES
    ('ROLE_STUDENT', 'College hostel student booking meals'),
    ('ROLE_WARDEN', 'Hostel warden monitoring and verifying demand'),
    ('ROLE_CANTEEN_MANAGER', 'Canteen manager planning preparation and surplus'),
    ('ROLE_ORGANISATION', 'NGO, Ashram, Old-Age Home or Charitable Organisation'),
    ('ROLE_SUPER_ADMIN', 'College Super Administrator');

INSERT INTO meal_types (code, display_name, sort_order) VALUES
    ('BREAKFAST', 'Breakfast', 1),
    ('LUNCH', 'Lunch', 2),
    ('DINNER', 'Dinner', 3);
