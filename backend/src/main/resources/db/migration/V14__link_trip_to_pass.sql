-- US2.1 (CL-41): unlocking needs a pass, so a trip records the pass it used. Trips from before passes have none.
ALTER TABLE trip ADD COLUMN pass_id BIGINT;
