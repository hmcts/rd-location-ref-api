package uk.gov.hmcts.reform.lrdapi.controllers.response;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import uk.gov.hmcts.reform.lrdapi.config.JacksonMapperSupport;
import uk.gov.hmcts.reform.lrdapi.domain.Jurisdiction;
import uk.gov.hmcts.reform.lrdapi.domain.OrgBusinessArea;
import uk.gov.hmcts.reform.lrdapi.domain.OrgSubBusinessArea;
import uk.gov.hmcts.reform.lrdapi.domain.OrgUnit;
import uk.gov.hmcts.reform.lrdapi.domain.Service;
import uk.gov.hmcts.reform.lrdapi.domain.ServiceToCcdCaseTypeAssoc;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LrdOrgInfoServiceResponseJacksonTest {

    private final JsonMapper mapper = JacksonMapperSupport.createJsonMapper();

    @Test
    void serializesSnakeCaseWireNames() {
        LrdOrgInfoServiceResponse response = sampleResponse();

        String json = mapper.writeValueAsString(response);

        assertThat(json).contains("\"service_id\"");
        assertThat(json).contains("\"service_code\":\"AAA6\"");
        assertThat(json).contains("\"org_unit\"");
        assertThat(json).doesNotContain("\"serviceId\"");
        assertThat(json).doesNotContain("\"serviceCode\"");
    }

    @Test
    void roundTripsSnakeCaseJson() {
        String json = """
            {
              "service_id": 42,
              "org_unit": "HMCTS",
              "business_area": "Civil",
              "sub_business_area": "Family",
              "jurisdiction": "Civil",
              "service_description": "Desc",
              "service_code": "AAA6",
              "service_short_description": "Short",
              "ccd_service_name": "CCD",
              "last_update": "2026-01-01T00:00:00",
              "ccd_case_types": ["MoneyClaimCase"]
            }
            """;

        LrdOrgInfoServiceResponse response = mapper.readValue(json, LrdOrgInfoServiceResponse.class);

        assertThat(response.getServiceId()).isEqualTo(42L);
        assertThat(response.getServiceCode()).isEqualTo("AAA6");
        assertThat(response.getOrgUnit()).isEqualTo("HMCTS");
        assertThat(response.getCcdCaseTypes()).containsExactly("MoneyClaimCase");
    }

    @Test
    void ignoresCamelCaseWireNames() {
        String json = """
            {
              "serviceId": 42,
              "serviceCode": "AAA6"
            }
            """;

        LrdOrgInfoServiceResponse response = mapper.readValue(json, LrdOrgInfoServiceResponse.class);

        assertThat(response.getServiceId()).isNull();
        assertThat(response.getServiceCode()).isNull();
    }

    private static LrdOrgInfoServiceResponse sampleResponse() {
        OrgUnit orgUnit = new OrgUnit(1L, "HMCTS");
        Service service = new Service();
        service.setServiceId(1L);
        service.setOrgUnit(orgUnit);
        service.setServiceCode("AAA6");
        service.setServiceDescription("Desc");
        service.setServiceShortDescription("Short");
        service.setOrgSubBusinessArea(new OrgSubBusinessArea(1L, "Family"));
        service.setOrgBusinessArea(new OrgBusinessArea(1L, "Civil"));
        service.setJurisdiction(new Jurisdiction(1L, "Civil"));
        service.setLastUpdate(LocalDateTime.of(2026, 1, 1, 0, 0));
        ServiceToCcdCaseTypeAssoc assoc = new ServiceToCcdCaseTypeAssoc();
        assoc.setId(1L);
        assoc.setCcdCaseType("MoneyClaimCase");
        assoc.setCcdServiceName("CCD");
        assoc.setService(service);
        service.setServiceToCcdCaseTypeAssocs(List.of(assoc));
        return new LrdOrgInfoServiceResponse(service);
    }
}
