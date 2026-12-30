package io.github.imsantidev.mypockets.category;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import io.github.imsantidev.mypockets.support.ApiResponse;
import io.github.imsantidev.mypockets.support.IntegrationTest;
import io.github.imsantidev.mypockets.support.TestUser;

class CategoryTest extends IntegrationTest {

    @Test
    void newUserReceivesTheStarterCategories() {
        ApiResponse categories = newUser().get("/categories").expect(200);
        assertThat(categories.json().size()).isEqualTo(8);
        categories.json().forEach(category -> assertThat(category.get("subcategories").size()).isPositive());
    }

    @Test
    void nameIsNormalizedAndUniqueEvenIfArchived() {
        TestUser user = newUser();
        ApiResponse category = user.category("  ánimo   propio ", " uno  dos ");
        assertThat(category.text("name")).isEqualTo("Ánimo propio");
        assertThat(category.json().get("subcategories").get(0).get("name").asString()).isEqualTo("Uno dos");
        String url = "/categories/" + category.text("oid");
        user.setActive(url, false).expect(200);
        user.post("/categories", Map.of("name", "ÁNIMO  PROPIO", "subcategories", List.of("x"))).expect(409);
        user.post("/categories", Map.of("name", "Animo propio", "subcategories", List.of("x"))).expect(201);
        user.put(url, Map.of("name", "animo PROPIO")).expect(409);
        user.put(url, Map.of("name", "ÁNIMO propio")).expect(200);
        user.post(url + "/subcategories", Map.of("name", "UNO DOS")).expect(409);
        user.post("/categories", Map.of("name", "Repeated", "subcategories", List.of("a", " A "))).expect(409);
    }

    @Test
    void categoryHasAtMostFiftySubcategories() {
        TestUser user = newUser();
        List<String> names = java.util.stream.IntStream.rangeClosed(1, 51).mapToObj(i -> "Sub " + i).toList();
        user.post("/categories", Map.of("name", "Big", "subcategories", names)).expect(400);
        user.post("/categories", Map.of("name", "Big", "subcategories", names.subList(0, 50))).expect(201);
    }

    @Test
    void lastActiveSubcategoryCannotBeArchived() {
        TestUser user = newUser();
        ApiResponse category = user.category("Pets", "Food", "Vet");
        String url = "/categories/" + category.text("oid") + "/subcategories/";
        String first = category.json().get("subcategories").get(0).get("oid").asString();
        String second = category.json().get("subcategories").get(1).get("oid").asString();
        user.setActive(url + first, false).expect(200);
        user.setActive(url + first, false).expect(200);
        user.setActive(url + second, false).expect(409);
        user.setActive(url + first, true).expect(200);
        user.setActive(url + second, false).expect(200);
    }

    @Test
    void simultaneousArchivingKeepsOneActiveSubcategory() throws Exception {
        TestUser user = newUser();
        for (int round = 0; round < 5; round++) {
            ApiResponse category = user.category("Round " + round, "A", "B");
            String url = "/categories/" + category.text("oid") + "/subcategories/";
            List<Callable<ApiResponse>> tasks = category.json().get("subcategories").valueStream()
                    .<Callable<ApiResponse>>map(sub -> () -> user.setActive(url + sub.get("oid").asString(), false))
                    .toList();
            assertThat(simultaneously(tasks)).extracting(ApiResponse::status).containsExactlyInAnyOrder(200, 409);
        }
    }

    @Test
    void simultaneousSubcategoriesThatDifferInCaseCreateOne() throws Exception {
        TestUser user = newUser();
        String url = "/categories/" + user.category("Base", "A").text("oid") + "/subcategories";
        assertThat(simultaneously(Stream.of("new", "NEW", "New", "nEW")
                .<Callable<ApiResponse>>map(name -> () -> user.post(url, Map.of("name", name))).toList()))
                .extracting(ApiResponse::status).containsExactlyInAnyOrder(201, 409, 409, 409);
    }

    @Test
    void simultaneousCategoriesWithNamesThatDifferInCaseCreateOne() throws Exception {
        TestUser user = newUser();
        for (int round = 0; round < 5; round++) {
            String suffix = " " + round;
            List<Callable<ApiResponse>> tasks = Stream.of("Trip", "TRIP", "TRip", "TRIp")
                    .map(name -> Map.of("name", name + suffix, "subcategories", List.of("a")))
                    .<Callable<ApiResponse>>map(body -> () -> user.post("/categories", body)).toList();
            assertThat(simultaneously(tasks)).as("statuses of round %d", round).extracting(ApiResponse::status)
                    .containsExactlyInAnyOrder(201, 409, 409, 409);
        }
    }
}
