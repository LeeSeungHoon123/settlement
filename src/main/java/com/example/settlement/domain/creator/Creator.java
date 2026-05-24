package com.example.settlement.domain.creator;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
public class Creator {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 외부 식별자 (예: "creator-1")
     * 샘플 데이터 및 API 요청에서 문자열 ID로 참조할 때 사용
     */
    @Column(nullable = false, unique = true)
    private String externalId; // creator-1

    @Column(nullable = false)
    private String name; //김강사

    @Builder
    public Creator(String externalId, String name) {
        this.externalId = externalId;
        this.name = name;
    }
}
