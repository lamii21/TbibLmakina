-- V8 : module Équipements (phase 2, EF-01 à EF-07).

-- Un nom de compteur est unique par équipement : l'import CSV (EF-06) identifie un compteur
-- par le couple (code équipement, nom du compteur).
CREATE UNIQUE INDEX uq_meters_equipment_name ON meters (equipment_id, lower(name)) WHERE deleted_at IS NULL;

-- Recherche du relevé précédent et du suivant (règle « un compteur ne recule pas »).
DROP INDEX ix_meter_readings_meter_time;
CREATE INDEX ix_meter_readings_meter_time ON meter_readings (meter_id, read_at) WHERE deleted_at IS NULL;

-- Filtres de la liste des équipements.
CREATE INDEX ix_equipment_criticality ON equipment (criticality) WHERE deleted_at IS NULL;
