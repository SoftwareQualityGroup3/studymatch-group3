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

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Uma execução do agrupamento. Nunca é alterada: gerar de novo cria outra. */
@Entity
@Table(name = "group_generation")
public class GroupGeneration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grouping_context_id", nullable = false)
    private GroupingContext context;

    @Column(name = "generated_at", nullable = false, updatable = false)
    private Instant generatedAt;

    @Column(name = "strategy", nullable = false, length = 50)
    private String strategy;

    @OneToMany(mappedBy = "generation", cascade = CascadeType.ALL)
    @OrderBy("number ASC")
    private List<StudentGroup> groups = new ArrayList<>();

    protected GroupGeneration() {
        // exigido pelo JPA
    }

    public GroupGeneration(GroupingContext context, String strategy) {
        this.context = context;
        this.strategy = strategy;
        // a base de dados guarda microssegundos; assim o POST e o GET devolvem o mesmo valor
        this.generatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public void addGroup(int number, int score, String explanation, List<Student> students) {
        StudentGroup group = new StudentGroup(this, number, score, explanation);
        students.forEach(group::addMember);
        groups.add(group);
    }

    public Long getId() {
        return id;
    }

    public GroupingContext getContext() {
        return context;
    }

    public Instant getGeneratedAt() {
        return generatedAt;
    }

    public String getStrategy() {
        return strategy;
    }

    public List<StudentGroup> getGroups() {
        return groups;
    }
}
