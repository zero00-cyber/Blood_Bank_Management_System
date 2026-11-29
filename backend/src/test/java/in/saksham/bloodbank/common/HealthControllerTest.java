package in.saksham.bloodbank.common;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthControllerTest {

    @Test
    void healthControllerReportsApplicationStatus() {
        var response = new HealthController().health();

        assertEquals("UP", response.get("status"));
        assertEquals("saksham-blood-bank-api", response.get("application"));
    }
}
