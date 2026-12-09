package uk.gov.hmcts.reform.lrdapi.domain;

import java.time.LocalDateTime;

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
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import java.time.LocalDateTime;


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

    @Column(name = "court_venue_id")
    private Long courtVenueId;

    @Column(name = "site_name")
    private String siteName;

    @Column(name = "epimms_id")
    private String epimmsId;

    @CreatedDate
    private LocalDateTime createdTime;

    @LastModifiedDate
    private LocalDateTime updatedTime;

    private String courtAddress;

    private String postcode;

    private String phoneNumber;

    private String courtLocationCode;

    private String welshSiteName;

    private String welshCourtAddress;

    private String courtName;

    private String venueName;

    @Column(name = "is_case_management_location")
    private String isCaseManagementLocation;

    @Column(name = "is_hearing_location")
    private String isHearingLocation;

    @Column(name = "welsh_venue_name")
    private String welshVenueName;

    @Column(name = "is_temporary_location")
    private String isTemporaryLocation;

    @Column(name = "is_nightingale_court")
    private String isNightingaleCourt;

    @Column(name = "welsh_court_name")
    private String welshCourtName;

    @Column(name = "uprn")
    private String uprn;

    @Column(name = "venue_ou_code")
    private String venueOuCode;

    @Column(name = "service_url")
    private String serviceUrl;

    @Column(name = "fact_url")
    private String factUrl;

    @Column(name = "external_short_name")
    private String externalShortName;

    @Column(name = "welsh_external_short_name")
    private String welshExternalShortName;

}
