package pt.studymatch.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Liga um estudante a um grupo (e à geração, para a restrição UNIQUE). */
@Entity
@Table(name = "student_group_member")
public class StudentGroupMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "generation_id", nullable = false)
    private GroupGeneration generation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private StudentGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    protected StudentGroupMember() {
        // exigido pelo JPA
    }

    StudentGroupMember(GroupGeneration generation, StudentGroup group, Student student) {
        this.generation = generation;
        this.group = group;
        this.student = student;
    }

    public GroupGeneration getGeneration() {
        return generation;
    }

    public StudentGroup getGroup() {
        return group;
    }

    public Student getStudent() {
        return student;
    }
}
