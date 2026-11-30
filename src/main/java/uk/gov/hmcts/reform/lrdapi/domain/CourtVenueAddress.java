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

@Entity(name = "court_venue_address")
@Table(name = "court_venue_address")
@Immutable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@IdClass(CourtVenueAddress.CourtVenueAddressId.class)
public class CourtVenueAddress implements Serializable {

    @Id
    @Column(name = "mrd_venue_id")
    private String mrdVenueId;

    @Id
    @Column(name = "address_type")
    private String type;

    @Id
    @Column(name = "language_code")
    private String language;

    @Column(name = "address")
    private String address;

    @Column(name = "post_code")
    private String postCode;

    @Column(name = "uprn")
    private String uprn;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class CourtVenueAddressId implements Serializable {
        private String mrdVenueId;
        private String type;
        private String language;
    }
}
