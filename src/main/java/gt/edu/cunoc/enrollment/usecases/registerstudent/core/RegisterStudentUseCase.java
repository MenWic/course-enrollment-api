package gt.edu.cunoc.enrollment.usecases.registerstudent.core;

import gt.edu.cunoc.enrollment.core.exception.CarnetAlreadyRegisteredException;
import gt.edu.cunoc.enrollment.core.port.out.IStudentRepository;
import gt.edu.cunoc.enrollment.domain.Student;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "registrar estudiante": el carné es único
@Service
public class RegisterStudentUseCase {
    private final IStudentRepository students;

    public RegisterStudentUseCase(IStudentRepository students) {
        this.students = students;
    }

    @Transactional
    public RegisterStudentResult execute(RegisterStudentCommand command) {
        Student student = Student.register(command.carnet(), command.name(), command.email());
        if (students.existsByCarnet(student.carnet())) {
            throw new CarnetAlreadyRegisteredException(student.carnet());
        }

        Student saved = students.save(student);
        return new RegisterStudentResult(saved.id(), saved.carnet(), saved.name(), saved.email());
    }
}
