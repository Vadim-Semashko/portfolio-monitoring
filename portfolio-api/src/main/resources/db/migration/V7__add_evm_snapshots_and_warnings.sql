ALTER TABLE earned_value_calculations
    ADD COLUMN bac NUMERIC(15, 2),
    ADD COLUMN planned_start_date DATE,
    ADD COLUMN planned_end_date DATE,
    ADD COLUMN warnings JSONB NOT NULL DEFAULT '[]'::jsonb;

ALTER TABLE earned_value_calculations
    ADD CONSTRAINT chk_evm_bac_non_negative
        CHECK (bac IS NULL OR bac >= 0),
    ADD CONSTRAINT chk_evm_snapshot_complete
        CHECK (
            (bac IS NULL AND planned_start_date IS NULL AND planned_end_date IS NULL)
            OR
            (bac IS NOT NULL AND planned_start_date IS NOT NULL AND planned_end_date IS NOT NULL
                AND planned_end_date >= planned_start_date)
        );

ALTER TABLE forecasts
    ADD COLUMN warnings JSONB NOT NULL DEFAULT '[]'::jsonb;
