ALTER TABLE users
    ADD COLUMN date_of_birth DATE CHECK (date_of_birth < CURRENT_DATE),
    ADD COLUMN sex VARCHAR(10) CHECK (sex IN ('MALE', 'FEMALE')),
    ADD COLUMN activity_level VARCHAR(30) CHECK (activity_level IN (
        'SEDENTARY', 'LIGHTLY_ACTIVE', 'MODERATELY_ACTIVE', 'VERY_ACTIVE', 'EXTRA_ACTIVE'
    )),
    ADD CONSTRAINT users_diet_mode_check CHECK (diet_mode IN ('LOSE_WEIGHT', 'MAINTAIN', 'GAIN_WEIGHT'));

COMMENT ON COLUMN users.kcal_per_day IS 'Daily calorie target in kcal, separate from estimated energy expenditure';
