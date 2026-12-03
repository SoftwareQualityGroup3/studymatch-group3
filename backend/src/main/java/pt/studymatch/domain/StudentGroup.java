package pt.studymatch.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

/** Um grupo de uma geração. */
@Entity
@Table(name = "student_group")
public class StudentGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "generation_id", nullable = false)
    private GroupGeneration generation;

    @Column(name = "group_number", nullable = false)
    private int number;

    @Column(name = "score", nullable = false)
    private int score;

    // JSON com a fotografia do grupo no momento da geração
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "explanation", nullable = false)
    private String explanation;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL)
    @OrderBy("id ASC")
    private List<StudentGroupMember> members = new ArrayList<>();

    protected StudentGroup() {
        // exigido pelo JPA
    }

    StudentGroup(GroupGeneration generation, int number, int score, String explanation) {
        this.generation = generation;
        this.number = number;
        this.score = score;
        this.explanation = explanation;
    }

    void addMember(Student student) {
        members.add(new StudentGroupMember(generation, this, student));
    }

    public GroupGeneration getGeneration() {
        return generation;
    }

    public int getNumber() {
        return number;
    }

    public int getScore() {
        return score;
    }

    public String getExplanation() {
        return explanation;
    }

    public List<StudentGroupMember> getMembers() {
        return members;
    }
}
