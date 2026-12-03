package com.cirosoft.chesifastasera;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.cirosoft.chesifastasera.models.Category;
import com.cirosoft.chesifastasera.models.Event;
import com.cirosoft.chesifastasera.repositories.EventRepository;


@SpringBootTest
@AutoConfigureMockMvc
class EventApiSecurityTest {
	
	// Must match src/test/resources/application.properties
	private static final String ADMIN_LOGIN = basicAuth("admin", "test-password");
	private static final String WRONG_LOGIN = basicAuth("admin", "wrong-password");
	
	private static final String VALID_EVENT = """
			{
				"title": "Sagra di prova",
				"startDate": "2027-07-10",
				"city": "Apricena",
				"place": "Cava dell'Erba",
				"category": "FESTIVAL",
				"free": true
			}
			""";
	
	private static final String UPDATED_EVENT = """
			{
				"title": "Titolo modificato",
				"startDate": "2027-07-11",
				"city": "Termoli",
				"category": "CONCERT",
				"free": false,
				"ticketPrice": "15 €"
			}
			""";
	
	private static final String INVALID_EVENT = """
			{ "title": "", "startDate": "2027-07-10", "city": "Apricena", "category": "FESTIVAL", "free": true }
			""";
	
	@Autowired
	private MockMvc mockMvc;
	
	@Autowired
	private EventRepository eventRepository;
	
	private static String basicAuth(String user, String password) {
		String credentials = user + ":" + password;
		return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
	}
	
	private Event saveEvent() {
		 Event event = new Event();
		 event.setTitle("Evento esistente");
		 event.setStartDate(LocalDate.of(2027, 7, 10));
		 event.setCity("Apricena");
		 event.setCategory(Category.CULTURE);
		 event.setFree(true);
		 return eventRepository.save(event);
	}
	
	@BeforeEach
	void cleanDatabase() {
		eventRepository.deleteAll();
	}
	
	
	@Test
	void getEvents_withoutLogin_returns200() throws Exception {
		mockMvc.perform(get("/api/events"))
		.andExpect(status().isOk());
	}
	
	@Test
	void getEvents_returnsSavedEvents() throws Exception {
		saveEvent();
	
		mockMvc.perform(get("/api/events"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.length()").value(1))
		.andExpect(jsonPath("$[0].title").value("Evento esistente"));
	}
	
	@Test
	void getEventById_whenMissing_returns404() throws Exception {
		mockMvc.perform(get("/api/events/99999"))
		.andExpect(status().isNotFound());
	}
	
	
	@Test
	void post_withoutLogin_returns401WithJsonBody() throws Exception {
		mockMvc.perform(post("/api/events")
				.contentType(MediaType.APPLICATION_JSON)
				.content(VALID_EVENT))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.message").isNotEmpty());
	
		assertEquals(0, eventRepository.count());
	}
	
	@Test
	void post_withWrongPassword_returns401() throws Exception {
		mockMvc.perform(post("/api/events")
				.header(HttpHeaders.AUTHORIZATION, WRONG_LOGIN)
				.contentType(MediaType.APPLICATION_JSON)
				.content(VALID_EVENT))
				.andExpect(status().isUnauthorized());
	
		assertEquals(0, eventRepository.count());
	}
	
	
	@Test
	void put_withoutLogin_returns401_andDoesNotChangeEvent() throws Exception {
		Event saved = saveEvent();
	
		mockMvc.perform(put("/api/events/{id}", saved.getId())
				.contentType(MediaType.APPLICATION_JSON)
				.content(UPDATED_EVENT))
				.andExpect(status().isUnauthorized());
	
	 assertEquals("Evento esistente", eventRepository.findById(saved.getId()).orElseThrow().getTitle());
	}
	
	@Test
	void delete_withoutLogin_returns401_andKeepsEvent() throws Exception {
		Event saved = saveEvent();
	
		mockMvc.perform(delete("/api/events/{id}", saved.getId()))
				.andExpect(status().isUnauthorized());
	
		assertEquals(1, eventRepository.count());
	}
	
	 
	@Test
	void post_withAdminLogin_returns201AndSavesEvent() throws Exception {
		mockMvc.perform(post("/api/events")
				.header(HttpHeaders.AUTHORIZATION, ADMIN_LOGIN)
				.contentType(MediaType.APPLICATION_JSON)
				.content(VALID_EVENT))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.title").value("Sagra di prova"))
				.andExpect(jsonPath("$.place").value("Cava dell'Erba"));
		assertEquals(1, eventRepository.count());
	}
	
	@Test
	void post_withAdminLoginAndInvalidBody_returns400WithDetails() throws Exception {
		mockMvc.perform(post("/api/events")
				.header(HttpHeaders.AUTHORIZATION, ADMIN_LOGIN)
				.contentType(MediaType.APPLICATION_JSON)
				.content(INVALID_EVENT))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Dati non validi"))
				.andExpect(jsonPath("$.details").isNotEmpty());
	
		assertEquals(0, eventRepository.count());
	}
	
	@Test
	void post_withTooLongPlace_returns400() throws Exception {
		String body = """
				{ "title": "Evento", "startDate": "2027-07-10", "city": "Apricena",
				"place": "%s", "category": "FESTIVAL", "free": true }
				""".formatted("x".repeat(256));

		mockMvc.perform(post("/api/events")
				.header(HttpHeaders.AUTHORIZATION, ADMIN_LOGIN)
				.contentType(MediaType.APPLICATION_JSON)
			 	.content(body))
	 		 	.andExpect(status().isBadRequest())
	 		 	.andExpect(jsonPath("$.details[0]").value("Il luogo non può superare i 255 caratteri"));

		assertEquals(0, eventRepository.count());
	 }
	
	@Test
	void put_withAdminLogin_updatesEvent() throws Exception {
		Event saved = saveEvent();
	
		mockMvc.perform(put("/api/events/{id}", saved.getId())
				.header(HttpHeaders.AUTHORIZATION, ADMIN_LOGIN)
				.contentType(MediaType.APPLICATION_JSON)
				.content(UPDATED_EVENT))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(saved.getId()))
				.andExpect(jsonPath("$.title").value("Titolo modificato"));
	
		assertEquals("Titolo modificato", eventRepository.findById(saved.getId()).orElseThrow().getTitle());
	}
	
	@Test
	void delete_withAdminLogin_returns204AndRemovesEvent() throws Exception {
		Event saved = saveEvent();
	
		mockMvc.perform(delete("/api/events/{id}", saved.getId())
				.header(HttpHeaders.AUTHORIZATION, ADMIN_LOGIN))
				.andExpect(status().isNoContent());
	
		assertFalse(eventRepository.existsById(saved.getId()));
	}
	
	@Test
	void delete_unknownEvent_withAdminLogin_returns404() throws Exception {
		mockMvc.perform(delete("/api/events/99999")
				.header(HttpHeaders.AUTHORIZATION, ADMIN_LOGIN))
		 		.andExpect(status().isNotFound());
	}
}
