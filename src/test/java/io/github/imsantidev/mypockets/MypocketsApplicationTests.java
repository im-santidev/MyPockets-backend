package io.github.imsantidev.mypockets;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import io.github.imsantidev.mypockets.support.TestDatabase;

@SpringBootTest
@Import(TestDatabase.class)
class MypocketsApplicationTests {

	@Test
	void contextLoads() {
	}

}
