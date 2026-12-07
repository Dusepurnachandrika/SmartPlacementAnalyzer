
package com.smartplacement.student;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRole;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public List<Student> getAllStudents(JwtPrincipal principal) {
        return switch (principal.role()) {
            case ADMIN -> studentRepository.findAll();
            case STUDENT -> studentRepository.findByUser_Id(requireStudentUserId(principal));
            case COMPANY -> throw new AccessDeniedException("Access denied");
        };
    }

    public Student getStudentById(Long id, JwtPrincipal principal) {
        if (principal.role() == UserRole.ADMIN) {
            return requireStudentById(id);
        }
        if (principal.role() == UserRole.STUDENT) {
            return studentRepository.findByIdAndUser_Id(id, requireStudentUserId(principal))
                    .orElseThrow(StudentNotFoundException::new);
        }
        throw new AccessDeniedException("Access denied");
    }

    @Transactional
    public Student createStudent(StudentRequest request) {

        if (studentRepository.existsByEmail(request.email())) {
            throw new StudentEmailConflictException();
        }

        Student student = new Student();
        student.setFullName(request.fullName());
        student.setEmail(request.email());
        student.setPhone(request.phone());
        student.setBranch(request.branch());
        student.setGraduationYear(request.graduationYear());
        student.setCgpa(request.cgpa());

        return saveStudent(student);
    }

    @Transactional
    public Student updateStudent(Long id, StudentRequest request, JwtPrincipal principal) {

        Student student = getStudentById(id, principal);

        if (studentRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new StudentEmailConflictException();
        }

        student.setFullName(request.fullName());
        student.setEmail(request.email());
        student.setPhone(request.phone());
        student.setBranch(request.branch());
        student.setGraduationYear(request.graduationYear());
        student.setCgpa(request.cgpa());

        return saveStudent(student);
    }

    @Transactional
    public void deleteStudent(Long id) {
        studentRepository.delete(requireStudentById(id));
    }

    private Student requireStudentById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(StudentNotFoundException::new);
    }

    private Student saveStudent(Student student) {
        try {
            return studentRepository.saveAndFlush(student);
        } catch (DataIntegrityViolationException exception) {
            boolean emailConflict = student.getId() == null
                    ? studentRepository.existsByEmail(student.getEmail())
                    : studentRepository.existsByEmailAndIdNot(student.getEmail(), student.getId());
            if (emailConflict) {
                throw new StudentEmailConflictException();
            }
            throw exception;
        }
    }

    private Long requireStudentUserId(JwtPrincipal principal) {
        Long userId = principal.userId();
        if (userId == null || userId <= 0) {
            throw new AccessDeniedException("Access denied");
        }
        return userId;
    }
}
