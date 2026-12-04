package uk.gov.hmcts.reform.lrdapi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import jakarta.validation.constraints.Size;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Optional;

@MappedSuperclass
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
@EqualsAndHashCode
public abstract class CourtVenueBase implements Serializable {

    @Column(name = "court_venue_id")
    private Long courtVenueId;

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

    private Boolean openForPublic;

    private LocalDateTime closedDate;

    private String dxAddress;

    private LocalDateTime courtOpenDate;

    @Column(name = "location_type")
    private String locationType;

    @Column(name = "parent_location")
    private String parentLocation;

    @Column(name = "mrd_building_location_id")
    private String mrdBuildingLocationId;

    @Id
    @Column(name = "mrd_venue_id")
    private String mrdVenueId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "court_type_id", referencedColumnName = "court_type_id",
        insertable = false, updatable = false, nullable = false)
    @Size(max = 16)
    private CourtType courtType;

    public Optional<LocalDateTime> getClosedDate() {
        return Optional.ofNullable(closedDate);
    }

    public Optional<LocalDateTime> getCourtOpenDate() {
        return Optional.ofNullable(courtOpenDate);
    }

    public Optional<Cluster> getCluster() {
        return Optional.ofNullable(cluster);
    }

    public Optional<Region> getRegion() {
        return Optional.ofNullable(region);
    }
}
