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


@Entity(name = "court_venue_use")
@Table(name = "court_venue_use_mapping")
@Immutable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@IdClass(CourtVenueUse.CourtVenueUseId.class)
public class CourtVenueUse implements Serializable {

    @Id
    @Column(name = "mrd_venue_id")
    private String mrdVenueId;

    @Id
    @Column(name = "use_type")
    private String useType;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class CourtVenueUseId implements Serializable {
        private String mrdVenueId;
        private String useType;
    }
}
