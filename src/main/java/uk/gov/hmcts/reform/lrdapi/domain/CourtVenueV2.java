package uk.gov.hmcts.reform.lrdapi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Formula;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity(name = "court_venue_v2")
@Immutable
@Getter
@NoArgsConstructor
@Setter
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@Table(name = "court_venue", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"epimms_id","service_code"}),
    @UniqueConstraint(columnNames = {"mrd_venue_id"})
})
public class CourtVenueV2 extends CourtVenueBase {

    @Column(name = "epimms_id")
    private String epimsId;

    @Column(name = "court_status_code")
    private String courtStatusCode;

    @Formula("court_status")
    private String legacyCourtStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "court_status_code", referencedColumnName = "court_status_code",
        insertable = false, updatable = false)
    private CourtStatus courtStatusRef;

    @Column(name = "district_registry_venue_id")
    private String districtRegistryVenueId;

    @Column(name = "appeal_centre_venue_id")
    private String appealCentreVenueId;

    @Column(name = "mrd_created_time")
    private LocalDateTime mrdCreatedTime;

    @Column(name = "mrd_updated_time")
    private LocalDateTime mrdUpdatedTime;

    @Column(name = "mrd_deleted_time")
    private LocalDateTime mrdDeletedTime;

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
}
