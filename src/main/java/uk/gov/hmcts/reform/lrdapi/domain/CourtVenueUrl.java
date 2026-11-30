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

@Entity(name = "court_venue_url")
@Table(name = "court_venue_url")
@Immutable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@IdClass(CourtVenueUrl.CourtVenueUrlId.class)
public class CourtVenueUrl implements Serializable {

    @Id
    @Column(name = "mrd_venue_id")
    private String mrdVenueId;

    @Id
    @Column(name = "url_type")
    private String type;

    @Column(name = "url")
    private String url;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class CourtVenueUrlId implements Serializable {
        private String mrdVenueId;
        private String type;
    }
}
