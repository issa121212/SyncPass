package com.duoc.cursos.integration;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.http.MediaType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.junit.jupiter.api.Assertions.*;

class CognitoProfileContractTest {
    final String issuer = "https://issuer.example";
    final RestClient.Builder builder = RestClient.builder();
    final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    final CognitoProfileService service = new CognitoProfileService(issuer + "/");
    CognitoProfileContractTest() { ReflectionTestUtils.setField(service,"client",builder.build()); }
    Jwt token(String value) { return Jwt.withTokenValue(value).header("alg","RS256").subject("subject").build(); }
    void discovery(String json) {
        server.expect(requestTo(issuer + "/.well-known/openid-configuration"))
            .andRespond(withSuccess(json,MediaType.APPLICATION_JSON));
    }
    @Test void verifiedProfileIsTrimmedCachedPerTokenAndEndpointIsReused() {
        discovery("{\"issuer\":\"https://issuer.example\",\"userinfo_endpoint\":\"https://userinfo.example\"}");
        server.expect(requestTo("https://userinfo.example")).andExpect(header("Authorization","Bearer first"))
            .andRespond(withSuccess("{\"sub\":\"subject\",\"name\":\" Ana \",\"email\":\" a@example.com \"}",MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://userinfo.example")).andExpect(header("Authorization","Bearer second"))
            .andRespond(withSuccess("{\"sub\":\"subject\",\"name\":42,\"email\":\"  \"}",MediaType.APPLICATION_JSON));
        var first=service.profile(token("first"));
        assertEquals(new CognitoProfileService.Profile("Ana","a@example.com"),first);
        assertEquals(first,service.profile(token("first")));
        assertEquals(new CognitoProfileService.Profile(null,null),service.profile(token("second")));
        server.verify();
    }
    @Test void discoveryMustMatchIssuerAndRequireHttpsBeforeSendingBearer() {
        for (String discovery : new String[]{"", "{\"issuer\":\"https://other.example\"}",
            "{\"issuer\":\"https://issuer.example\"}",
            "{\"issuer\":\"https://issuer.example\",\"userinfo_endpoint\":\"http://unsafe.example\"}"}) {
            server.reset(); discovery(discovery);
            var result=service.profile(token("token-"+discovery));
            assertEquals(new CognitoProfileService.Profile(null,null),result);
            assertEquals(result,service.profile(token("token-"+discovery)));
            server.verify();
        }
    }
    @Test void wrongSubjectEmptyBodyAndProviderOutageNeverSupplyAnotherPersonsProfile() {
        discovery("{\"issuer\":\"https://issuer.example\",\"userinfo_endpoint\":\"https://userinfo.example\"}");
        server.expect(requestTo("https://userinfo.example"))
            .andRespond(withSuccess("{\"sub\":\"other\",\"name\":\"Other user\"}",MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://userinfo.example")).andRespond(withSuccess("",MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://userinfo.example")).andRespond(withServerError());
        for(String value:new String[]{"wrong-subject","empty-body","provider-down"})
            assertEquals(new CognitoProfileService.Profile(null,null),service.profile(token(value)));
        server.verify();
    }
}
