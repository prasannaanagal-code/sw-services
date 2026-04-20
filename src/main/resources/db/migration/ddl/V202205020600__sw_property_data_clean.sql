-- This migration updates existing property_id data using eg_pt_property table.
-- That table belongs to the Property Tax service (pt-services) which is not
-- deployed in this standalone demo environment. Since this is a fresh DB with
-- no existing rows, this migration is safely skipped as a no-op.
SELECT 1;