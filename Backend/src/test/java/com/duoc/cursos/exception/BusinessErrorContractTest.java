package com.duoc.cursos.exception;

import com.duoc.cursos.domain.BusinessError;
import com.duoc.cursos.domain.BusinessException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class BusinessErrorContractTest {
    @ParameterizedTest
    @CsvSource({"BAD_REQUEST,400", "UNAUTHORIZED,401", "FORBIDDEN,403", "NOT_FOUND,404",
                "CONFLICT,409", "UNPROCESSABLE_ENTITY,422"})
    void traduceReglasAlContratoHttpSinPerderElMensaje(BusinessError code, int status) {
        var response = new GlobalExceptionHandler().handleBusiness(new BusinessException(code, "Regla rechazada"));
        assertEquals(status, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(status, response.getBody().status());
        assertEquals(code.name(), response.getBody().error());
        assertEquals("Regla rechazada", response.getBody().mensaje());
        assertTrue(response.getBody().detalles().isEmpty());
    }
}
