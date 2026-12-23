ALTER TABLE courses ADD COLUMN available_seats INTEGER;

UPDATE courses
SET available_seats = capacity - (SELECT COUNT(*) FROM course_assignments WHERE course_id = courses.id);

-- La base rechaza un cupo negativo aunque falle la regla de la aplicación
ALTER TABLE courses
    ALTER COLUMN available_seats SET NOT NULL,
    ADD CONSTRAINT ck_courses_available_seats CHECK (available_seats >= 0);
