package gt.edu.cunoc.enrollment.usecases.listcoursestudents.core;

import java.time.Instant;

// Modelo de lectura: un estudiante asignado al curso y cuándo se asignó
public record CourseStudent(Long id, String carnet, String name, Instant assignedAt) {
}
