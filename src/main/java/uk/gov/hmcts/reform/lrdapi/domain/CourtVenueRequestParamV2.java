package uk.gov.hmcts.reform.lrdapi.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Builder
public class CourtVenueRequestParamV2 {

    private List<String> epimsIds;
    private List<String> mrdVenueIds;
    private String serviceCode;
    private List<String> serviceCodes;
    private Integer regionId;
    private Integer clusterId;
    private String buildingLocationId;
    private List<String> useMappingCodes;
    private String locationType;
    private boolean filterOpenVenues;
    private String searchString;
    private List<String> searchNameTypes;
    private List<String> searchAddressTypes;
    private List<String> searchLanguageCodes;
}
