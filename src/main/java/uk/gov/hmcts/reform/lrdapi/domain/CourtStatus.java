package uk.gov.hmcts.reform.lrdapi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;

@Entity(name = "court_status")
@Table(name = "court_status")
@Immutable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CourtStatus implements Serializable {

    @Id
    @Column(name = "court_status_code")
    private String courtStatusCode;

    @Column(name = "court_status_desc")
    private String courtStatusDesc;

    @Column(name = "court_status_desc_cy")
    private String courtStatusDescCy;
}
