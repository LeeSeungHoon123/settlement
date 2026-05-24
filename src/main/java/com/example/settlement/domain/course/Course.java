package com.example.settlement.domain.course;

import com.example.settlement.domain.creator.Creator;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 외부 식별자 (예: "course-1")
     */
    @Column(nullable = false, unique = true)
    private String externalId;


    // 하나의 creator가 많은 course를 만들 수 있다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id", nullable = false)
    private Creator creator;

    @Column(nullable = false)
    private String title;

    @Builder
    public Course(String externalId, Creator creator, String title) {
        this.externalId = externalId;
        this.creator = creator;
        this.title = title;
    }
}
