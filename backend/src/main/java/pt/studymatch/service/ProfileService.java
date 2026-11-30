package pt.studymatch.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import pt.studymatch.domain.AcademicRecord;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.StudentProfile;
import pt.studymatch.domain.TestSession;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.repository.AcademicRecordRepository;
import pt.studymatch.repository.StudentRepository;
import pt.studymatch.repository.TestSessionRepository;

@Service
public class ProfileService {

    private final StudentRepository studentRepository;
    private final AcademicRecordRepository academicRecordRepository;
    private final ProfileCalculator profileCalculator;
    private final TestSessionRepository testSessionRepository;

    public ProfileService(StudentRepository studentRepository,
                          AcademicRecordRepository academicRecordRepository,
                          ProfileCalculator profileCalculator,
                          TestSessionRepository testSessionRepository) {
        this.studentRepository = studentRepository;
        this.academicRecordRepository = academicRecordRepository;
        this.profileCalculator = profileCalculator;
        this.testSessionRepository = testSessionRepository;
    }

    public StudentProfile getProfileForStudent(Long studentId) {
        if (!studentRepository.existsById(studentId)) {
            throw new StudentNotFoundException(studentId);
        }

        List<AcademicRecord> records = academicRecordRepository.findByStudent_Id(studentId);

        // Só os testes terminados contam como evidência (ADR-004).
        Map<Competency, Double> testScores = new EnumMap<>(Competency.class);
        for (TestSession session : testSessionRepository.findByStudentId(studentId)) {
            if (session.isFinished() && session.getScore() != null) {
                testScores.put(session.getCompetency(), session.getScore().doubleValue());
            }
        }

        return profileCalculator.calculate(records, testScores);
    }
}
