package uk.gov.hmcts.reform.lrdapi.controllers.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class LrdCourtVenueV2Response implements Serializable {

    @JsonProperty("mrd_venue_id")
    private String mrdVenueId;

    @JsonProperty("epims_id")
    private String epimsId;

    @JsonProperty("mrd_building_location_id")
    private String mrdBuildingId;

    @JsonProperty("service_code")
    private String serviceCode;

    @JsonProperty("court_status_code")
    private String courtStatusCode;

    @JsonProperty("court_status_description")
    private String courtStatusDescription;

    @JsonProperty("court_status_description_cy")
    private String courtStatusDescriptionCy;

    @JsonProperty("open_date")
    private String openDate;

    @JsonProperty("closed_date")
    private String closedDate;

    @JsonProperty("open_for_public")
    private Boolean openForPublic;

    @JsonProperty("dx_address")
    private String dxAddress;

    @JsonProperty("region_id")
    private String regionId;

    @JsonProperty("region_name")
    private String regionName;

    @JsonProperty("region_name_cy")
    private String regionNameCy;

    @JsonProperty("cluster_id")
    private String clusterId;

    @JsonProperty("cluster_name")
    private String clusterName;

    @JsonProperty("cluster_name_cy")
    private String clusterNameCy;

    @JsonProperty("location_type")
    private String locationType;

    @JsonProperty("court_use")
    private List<String> courtUse;

    @JsonProperty("parent_location")
    private String parentLocation;

    @JsonProperty("parent_venue_id")
    private String parentVenueId;

    @JsonProperty("district_registry_venue_id")
    private String districtRegistryVenueId;

    @JsonProperty("appeal_centre_venue_id")
    private String appealCentreVenueId;

    @JsonProperty("reference_codes")
    private List<ReferenceCode> referenceCodes;

    @JsonProperty("urls")
    private List<Url> urls;

    @JsonProperty("names")
    private List<Name> names;

    @JsonProperty("addresses")
    private List<Address> addresses;

    @JsonProperty("contacts")
    private List<Contact> contacts;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class ReferenceCode implements Serializable {
        @JsonProperty("type")
        private String type;
        @JsonProperty("code")
        private String code;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Url implements Serializable {
        @JsonProperty("type")
        private String type;
        @JsonProperty("url")
        private String urlValue;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Name implements Serializable {
        @JsonProperty("type")
        private String type;
        @JsonProperty("language")
        private String language;
        @JsonProperty("name")
        private String nameValue;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Address implements Serializable {
        @JsonProperty("type")
        private String type;
        @JsonProperty("address")
        private String addressValue;
        @JsonProperty("post_code")
        private String postCode;
        @JsonProperty("uprn")
        private String uprn;
        @JsonProperty("language")
        private String language;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Contact implements Serializable {
        @JsonProperty("method")
        private String method;
        @JsonProperty("type")
        private String type;
        @JsonProperty("value")
        private String value;
    }
}
