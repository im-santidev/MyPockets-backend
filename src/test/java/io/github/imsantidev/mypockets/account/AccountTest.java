package io.github.imsantidev.mypockets.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import io.github.imsantidev.mypockets.support.ApiResponse;
import io.github.imsantidev.mypockets.support.IntegrationTest;
import io.github.imsantidev.mypockets.support.TestUser;

class AccountTest extends IntegrationTest {

    @Test
    void nameIsUniqueIgnoringCaseAndOuterSpacesEvenIfArchived() {
        TestUser user = newUser();
        String oid = user.account("  Ahorro Añil ", "BANK", "COP", "0");
        assertThat(user.get("/accounts/" + oid).text("name")).isEqualTo("Ahorro Añil");
        user.createAccount("AHORRO AÑIL", "CASH", "USD", "0").expect(409);
        user.createAccount("Ahorro Anil", "BANK", "COP", "0").expect(201);
        user.setActive("/accounts/" + oid, false).expect(200);
        user.createAccount("ahorro añil", "BANK", "COP", "0").expect(409);
        user.put("/accounts/" + oid, Map.of("name", "ahorro AÑIL", "initialBalance", 1)).expect(200);
        user.setActive("/accounts/" + oid, true).expect(200);
        newUser().createAccount("Ahorro Añil", "BANK", "COP", "0").expect(201);
    }

    @ParameterizedTest(name = "{0} with {1} -> {2}")
    @CsvSource({ "CASH, -0.01, 400", "DIGITAL_WALLET, -1, 400", "BANK, -0.01, 201", "CREDIT_CARD, -500000, 201",
            "CASH, 0, 201", "CREDIT_CARD, 10.50, 201", "BANK, 99999999999999999.99, 201",
            "BANK, -99999999999999999.99, 201", "BANK, 100000000000000000, 400", "BANK, 0.001, 400" })
    void initialBalanceLimits(String type, String balance, int status) {
        ApiResponse response = newUser().createAccount("Limit", type, "COP", balance).expect(status);
        if (status == 201) {
            assertThat(response.decimal("initialBalance")).isEqualByComparingTo(balance);
        }
    }

    @Test
    void simultaneousAccountsWithTheSameNameCreateOne() throws Exception {
        TestUser user = newUser();
        assertThat(createAtOnce(user, "Nequi", "Nequi", "Nequi", "Nequi"))
                .containsExactlyInAnyOrder(201, 409, 409, 409);
    }

    @Test
    void simultaneousAccountsWithNamesThatDifferInCaseCreateOne() throws Exception {
        TestUser user = newUser();
        for (int round = 0; round < 5; round++) {
            assertThat(createAtOnce(user, "nequi" + round, "NEQUI" + round, "Nequi" + round, "nEQUI" + round))
                    .as("statuses of round %d", round)
                    .containsExactlyInAnyOrder(201, 409, 409, 409);
        }
    }

    private static List<Integer> createAtOnce(TestUser user, String... names) throws Exception {
        return simultaneously(Stream.of(names)
                .<Callable<ApiResponse>>map(name -> () -> user.createAccount(name, "BANK", "COP", "0")).toList())
                .stream().map(ApiResponse::status).toList();
    }
}
