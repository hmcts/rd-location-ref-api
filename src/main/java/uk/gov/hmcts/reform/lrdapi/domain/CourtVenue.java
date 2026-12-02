package uk.gov.hmcts.reform.lrdapi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Immutable;

/**
 * V1 court venue mapping. Kept for backward compatibility until V1 API is deprecated.
 */
@Entity(name = "court_venue")
@Immutable
@Getter
@NoArgsConstructor
@Setter
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@Table(name = "court_venue", uniqueConstraints = @UniqueConstraint(columnNames = {"epimms_id","service_code"}))
public class CourtVenue extends CourtVenueBase {

    @Column(name = "epimms_id")
    private String epimmsId;

}
