-- Una asignación previa toma la fecha de esta migración; las nuevas siempre traen la suya
ALTER TABLE course_assignments ADD COLUMN assigned_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now();
ALTER TABLE course_assignments ALTER COLUMN assigned_at DROP DEFAULT;

CREATE INDEX ix_course_assignments_course_assigned_at ON course_assignments (course_id, assigned_at);
