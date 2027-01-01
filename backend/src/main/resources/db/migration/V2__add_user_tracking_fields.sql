ALTER TABLE users
    ADD COLUMN weight NUMERIC(5, 2) CHECK (weight > 0),
    ADD COLUMN height NUMERIC(5, 2) CHECK (height > 0),
    ADD COLUMN diet_mode VARCHAR(50),
    ADD COLUMN kcal_per_day INTEGER CHECK (kcal_per_day > 0),
    ADD COLUMN protein_per_day INTEGER CHECK (protein_per_day >= 0),
    ADD COLUMN carb_per_day INTEGER CHECK (carb_per_day >= 0),
    ADD COLUMN fat_per_day INTEGER CHECK (fat_per_day >= 0);

COMMENT ON COLUMN users.weight IS 'Weight in kilograms';
COMMENT ON COLUMN users.height IS 'Height in centimeters';
COMMENT ON COLUMN users.protein_per_day IS 'Daily protein target in grams';
COMMENT ON COLUMN users.carb_per_day IS 'Daily carbohydrate target in grams';
COMMENT ON COLUMN users.fat_per_day IS 'Daily fat target in grams';
