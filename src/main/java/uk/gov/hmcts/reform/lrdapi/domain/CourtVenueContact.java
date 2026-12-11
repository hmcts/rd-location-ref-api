package uk.gov.hmcts.reform.lrdapi.domain;

import java.io.Serializable;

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

@Entity(name = "court_venue_contact")
@Table(name = "court_venue_contact_details")
@Immutable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@IdClass(CourtVenueContact.CourtVenueContactId.class)
public class CourtVenueContact implements Serializable {

    @Id
    @Column(name = "mrd_venue_id")
    private String mrdVenueId;

    @Id
    @Column(name = "contact_method_code")
    private String method;

    @Id
    @Column(name = "contact_type")
    private String type;

    @Column(name = "contact_detail")
    private String value;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class CourtVenueContactId implements Serializable {
        private String mrdVenueId;
        private String method;
        private String type;
    }
}
