package uk.gov.hmcts.reform.lrdapi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;

@Entity(name = "court_venue_reference_code")
@Table(name = "court_venue_reference_code")
@Immutable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@IdClass(CourtVenueReferenceCode.CourtVenueReferenceCodeId.class)
public class CourtVenueReferenceCode implements Serializable {

    @Id
    @Column(name = "mrd_venue_id")
    private String mrdVenueId;

    @Id
    @Column(name = "reference_code_type")
    private String type;

    @Column(name = "reference_code")
    private String value;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class CourtVenueReferenceCodeId implements Serializable {
        private String mrdVenueId;
        private String type;
    }
}
