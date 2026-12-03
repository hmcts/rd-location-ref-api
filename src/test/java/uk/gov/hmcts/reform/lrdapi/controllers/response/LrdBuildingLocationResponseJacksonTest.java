package uk.gov.hmcts.reform.lrdapi.controllers.response;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import uk.gov.hmcts.reform.lrdapi.config.JacksonMapperSupport;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class LrdBuildingLocationResponseJacksonTest {

    private final JsonMapper mapper = JacksonMapperSupport.createJsonMapper();

    @Test
    void serializesSnakeCaseWireNames() {
        LrdBuildingLocationResponse response = LrdBuildingLocationResponse.builder()
            .buildingLocationId("1")
            .buildingLocationName("Aberdeen")
            .epimmsId("123")
            .buildingLocationStatus("OPEN")
            .region("Scotland")
            .regionId("9")
            .courtVenues(Set.of())
            .build();

        String json = mapper.writeValueAsString(response);

        assertThat(json).contains("\"building_location_id\"");
        assertThat(json).contains("\"building_location_name\"");
        assertThat(json).contains("\"epimms_id\"");
        assertThat(json).doesNotContain("\"buildingLocationId\"");
        assertThat(json).doesNotContain("\"buildingLocationName\"");
    }

    @Test
    void roundTripsSnakeCaseJson() {
        String json = """
            {
              "building_location_id": "1",
              "building_location_name": "Aberdeen",
              "epimms_id": "123",
              "building_location_status": "OPEN",
              "region": "Scotland",
              "region_id": "9",
              "court_venues": []
            }
            """;

        LrdBuildingLocationResponse response = mapper.readValue(json, LrdBuildingLocationResponse.class);

        assertThat(response.getBuildingLocationId()).isEqualTo("1");
        assertThat(response.getBuildingLocationName()).isEqualTo("Aberdeen");
        assertThat(response.getEpimmsId()).isEqualTo("123");
        assertThat(response.getRegionId()).isEqualTo("9");
    }
}
