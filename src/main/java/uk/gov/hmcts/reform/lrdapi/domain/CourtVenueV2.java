package uk.gov.hmcts.reform.lrdapi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

@Entity(name = "court_venue_v2")
@Immutable
@AllArgsConstructor
@Getter
@NoArgsConstructor
@Setter
@Builder
@EqualsAndHashCode
@Table(name = "court_venue", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"epims_id","service_code"}),
    @UniqueConstraint(columnNames = {"mrd_venue_id"})
})
public class CourtVenueV2 implements Serializable {

    @Column(name = "court_venue_id")
    private Long courtVenueId;

    @Column(name = "site_name")
    private String siteName;

    @Column(name = "epims_id")
    private String epimsId;

    @Column(name = "service_code")
    private String serviceCode;

    @CreatedDate
    private LocalDateTime createdTime;

    @LastModifiedDate
    private LocalDateTime updatedTime;

    @Column(name = "region_id")
    private String regionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id", referencedColumnName = "region_id",
        insertable = false, updatable = false, nullable = false)
    private Region region;

    @Column(name = "court_type_id")
    private String courtTypeId;

    @Column(name = "cluster_id")
    private String clusterId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cluster_id", referencedColumnName = "cluster_id",
        insertable = false, updatable = false, nullable = false)
    private Cluster cluster;

    private String openForPublic;

    private String courtAddress;

    private String postcode;

    private String phoneNumber;

    private LocalDateTime closedDate;

    private String courtLocationCode;

    private String dxAddress;

    private String welshSiteName;

    private String welshCourtAddress;

    private String courtStatus;

    private String courtName;

    private LocalDateTime courtOpenDate;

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

    @Column(name = "location_type")
    private String locationType;

    @Column(name = "parent_location")
    private String parentLocation;

    @Column(name = "welsh_court_name")
    private String welshCourtName;

    @Column(name = "uprn")
    private String uprn;

    @Column(name = "venue_ou_code")
    private String venueOuCode;

    @Column(name = "mrd_build_location_id")
    private String mrdBuildingLocationId;

    @Id
    @Column(name = "mrd_venue_id")
    private String mrdVenueId;

    @Column(name = "service_url")
    private String serviceUrl;

    @Column(name = "fact_url")
    private String factUrl;

    @Column(name = "court_status_code")
    private String courtStatusCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "court_status_code", referencedColumnName = "court_status_code",
        insertable = false, updatable = false)
    private CourtStatus courtStatusRef;

    @Column(name = "district_registry_venue_id")
    private String districtRegistryVenueId;

    @Column(name = "appeal_centre_venue_id")
    private String appealCentreVenueId;

    @Column(name = "effective_from_date")
    private LocalDate effectiveFromDate;

    @Column(name = "effective_to_date")
    private LocalDate effectiveToDate;

    @Column(name = "mrd_created_time")
    private LocalDateTime mrdCreatedTime;

    @Column(name = "mrd_updated_time")
    private LocalDateTime mrdUpdatedTime;

    @Column(name = "mrd_deleted_time")
    private LocalDateTime mrdDeletedTime;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "court_type_id", referencedColumnName = "court_type_id",
        insertable = false, updatable = false, nullable = false)
    @Size(max = 16)
    private CourtType courtType;

    @Column(name = "external_short_name")
    private String externalShortName;

    @Column(name = "welsh_external_short_name")
    private String welshExternalShortName;

    public Optional<LocalDateTime> getClosedDate() {
        return Optional.ofNullable(closedDate);
    }

    public Optional<LocalDateTime> getCourtOpenDate() {
        return Optional.ofNullable(courtOpenDate);
    }

    public Optional<Cluster> getCluster() {
        return Optional.ofNullable(cluster);
    }

    @OneToMany(fetch = FetchType.LAZY)
    @JoinColumn(name = "mrd_venue_id", referencedColumnName = "mrd_venue_id",
        insertable = false, updatable = false)
    @Builder.Default
    private Set<CourtVenueName> names = new HashSet<>();

    @OneToMany(fetch = FetchType.LAZY)
    @JoinColumn(name = "mrd_venue_id", referencedColumnName = "mrd_venue_id",
        insertable = false, updatable = false)
    @Builder.Default
    private Set<CourtVenueAddress> addresses = new HashSet<>();

    @OneToMany(fetch = FetchType.LAZY)
    @JoinColumn(name = "mrd_venue_id", referencedColumnName = "mrd_venue_id",
        insertable = false, updatable = false)
    @Builder.Default
    private Set<CourtVenueContact> contacts = new HashSet<>();

    @OneToMany(fetch = FetchType.LAZY)
    @JoinColumn(name = "mrd_venue_id", referencedColumnName = "mrd_venue_id",
        insertable = false, updatable = false)
    @Builder.Default
    private Set<CourtVenueUse> uses = new HashSet<>();

    @OneToMany(fetch = FetchType.LAZY)
    @JoinColumn(name = "mrd_venue_id", referencedColumnName = "mrd_venue_id",
        insertable = false, updatable = false)
    @Builder.Default
    private Set<CourtVenueUrl> urls = new HashSet<>();

    @OneToMany(fetch = FetchType.LAZY)
    @JoinColumn(name = "mrd_venue_id", referencedColumnName = "mrd_venue_id",
        insertable = false, updatable = false)
    @Builder.Default
    private Set<CourtVenueReferenceCode> referenceCodes = new HashSet<>();

    public Optional<Region> getRegion() {
        return Optional.ofNullable(region);
    }
}
