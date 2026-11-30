package egovframework.example.sample.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import egovframework.example.sample.service.SampleVO;

/**
 * [게시판] 보안 점검 항목 테스트 : 보안 헤더, 서버 입력값 검증, 표준 HTTP 상태코드(400/404)
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EgovSampleSecurityTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	@DisplayName("모든 응답에 보안 헤더가 추가된다")
	void 보안헤더() throws Exception {
		mockMvc.perform(get("/")).andExpect(status().isOk())
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string("X-Frame-Options", "DENY"))
				.andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
				.andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
				.andExpect(header().doesNotExist("Strict-Transport-Security"));
		mockMvc.perform(get("/").secure(true))
				.andExpect(header().string("Strict-Transport-Security", containsString("max-age=")));
	}

	@Test
	@DisplayName("없는 URL 은 500 이 아니라 404 로 응답한다")
	void 없는URL_404() throws Exception {
		mockMvc.perform(get("/nonexist")).andExpect(status().isNotFound());
		mockMvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
	}

	@Test
	@DisplayName("숫자 파라미터에 문자를 넣으면 500 이 아니라 400 으로 응답한다")
	void 타입오류_400() throws Exception {
		mockMvc.perform(post("/egovSampleList.do").param("pageIndex", "abc")).andExpect(status().isBadRequest());
	}

	@ParameterizedTest
	@CsvSource({ "0, 1", "-5, 1", "2147483647, LAST" })
	@DisplayName("페이지 번호는 1 ~ 마지막 페이지로 보정된다")
	void 페이지번호_보정(String pageIndex, String expected) throws Exception {
		MvcResult result = mockMvc.perform(post("/egovSampleList.do").param("pageIndex", pageIndex))
				.andExpect(status().isOk()).andReturn();
		SampleVO criteria = (SampleVO) result.getModelAndView().getModel().get("sampleVO");
		if ("LAST".equals(expected)) {
			org.egovframe.rte.ptl.mvc.tags.ui.pagination.PaginationInfo paginationInfo = (org.egovframe.rte.ptl.mvc.tags.ui.pagination.PaginationInfo) result.getModelAndView()
					.getModel().get("paginationInfo");
			assertThat(criteria.getPageIndex()).isEqualTo(paginationInfo.getTotalPageCount());
		} else {
			assertThat(criteria.getPageIndex()).isEqualTo(Integer.parseInt(expected));
		}
	}

	@ParameterizedTest
	@ValueSource(strings = { "abc", "2", "" })
	@DisplayName("검색조건이 0/1 이 아니면 검색하지 않고 목록을 보여준다")
	void 검색조건_오류값(String searchCondition) throws Exception {
		mockMvc.perform(post("/egovSampleList.do").param("searchCondition", searchCondition).param("searchKeyword", "x"))
				.andExpect(status().isOk()).andExpect(view().name("sample/egovSampleList"));
	}

	@Test
	@DisplayName("잘못된 language 값은 무시한다")
	void 잘못된로케일_무시() throws Exception {
		mockMvc.perform(get("/").param("language", "../../")).andExpect(status().isOk());
	}

	@ParameterizedTest
	@CsvSource({ "name, 51", "description, 201", "regUser, 11" })
	@DisplayName("DB 컬럼 길이를 넘는 입력은 등록 화면에서 검증 오류로 처리한다")
	void 길이초과_검증(String field, int length) throws Exception {
		StringBuilder value = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			value.append('x');
		}
		MockHttpServletRequestBuilder request = post("/addSample.do").param("name", "n").param("description", "d")
				.param("regUser", "u").param("useYn", "Y").param(field, value.toString());
		mockMvc.perform(request).andExpect(status().isOk()).andExpect(view().name("sample/egovSampleRegister"))
				.andExpect(model().attributeHasFieldErrors("sampleVO", field))
				.andExpect(content().string(containsString("form-error-list")));
	}

	@Test
	@DisplayName("사용여부는 Y/N 만 허용한다")
	void 사용여부_검증() throws Exception {
		mockMvc.perform(post("/addSample.do").param("name", "n").param("description", "d").param("regUser", "u")
				.param("useYn", "ZZ")).andExpect(status().isOk()).andExpect(view().name("sample/egovSampleRegister"))
				.andExpect(model().attributeHasFieldErrors("sampleVO", "useYn"));
	}

	/** 화면 검증(EgovValidation.js required, JavaScript String.trim)이 빈 값으로 보는 공백 문자 입력 */
	private static final String[] BLANKS = { " ", "   ", "\t", "\r\n", "　", " ", "﻿", " \t　\n" };

	/** 필수 3개 필드 중 field 만 value 로, 나머지는 정상값으로 등록 요청한다. (같은 파라미터를 중복 전송하지 않음) */
	private static MockHttpServletRequestBuilder addSample(String field, String value) {
		MockHttpServletRequestBuilder request = post("/addSample.do").param("useYn", "Y");
		for (String name : new String[] { "name", "description", "regUser" }) {
			request.param(name, name.equals(field) ? value : "v");
		}
		return request;
	}

	private static String repeat(char c, int count) {
		StringBuilder sb = new StringBuilder(count);
		for (int i = 0; i < count; i++) {
			sb.append(c);
		}
		return sb.toString();
	}

	@ParameterizedTest
	@ValueSource(strings = { "name", "description", "regUser" })
	@DisplayName("공백 문자만 입력한 필수값은 화면 검증과 같이 서버에서도 검증 오류로 처리한다")
	// 반각 공백 · 탭 · 줄바꿈은 trim 후 빈 값(@EgovNullCheck), 전각 공백 · NBSP · BOM 은 @Pattern 에서 오류 1건
	void 공백만입력_검증(String field) throws Exception {
		for (String blank : BLANKS) {
			mockMvc.perform(addSample(field, blank)).andExpect(status().isOk())
					.andExpect(view().name("sample/egovSampleRegister"))
					.andExpect(model().attributeErrorCount("sampleVO", 1))
					.andExpect(model().attributeHasFieldErrors("sampleVO", field));
		}
	}

	@ParameterizedTest
	@ValueSource(strings = { "name", "description", "regUser" })
	@DisplayName("빈 값은 @EgovNullCheck 오류 하나만 발생한다 (공백 검증과 중복되지 않음)")
	void 빈값_검증(String field) throws Exception {
		mockMvc.perform(addSample(field, "")).andExpect(status().isOk())
				.andExpect(model().attributeErrorCount("sampleVO", 1))
				.andExpect(model().attributeHasFieldErrorCode("sampleVO", field, "EgovNullCheck"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "a", " a ", "가 나", "　값　", "줄\n바꿈" })
	@DisplayName("공백 외 문자가 있는 값은 정상 등록된다")
	void 공백포함_정상값(String value) throws Exception {
		for (String field : new String[] { "name", "description", "regUser" }) {
			mockMvc.perform(addSample(field, value)).andExpect(status().is3xxRedirection())
					.andExpect(model().hasNoErrors());
		}
	}

	@Test
	@DisplayName("HTMLTagFilter 가 요청 파라미터의 특수문자를 HTML 엔티티로 바꾼 뒤 바인딩한다 (web-sample 과 동일)")
	void HTML태그필터_변환() throws Exception {
		// description 길이 초과로 등록 화면을 다시 보여주게 하고, 바인딩된 name 값을 확인한다.
		MvcResult result = mockMvc.perform(post("/addSample.do").param("name", "<b>&'\"")
				.param("description", repeat('d', 201)).param("regUser", "u").param("useYn", "Y"))
				.andExpect(view().name("sample/egovSampleRegister")).andReturn();
		SampleVO sampleVO = (SampleVO) result.getModelAndView().getModel().get("sampleVO");
		assertThat(sampleVO.getName()).isEqualTo("&lt;b&gt;&amp;&apos;&quot;");
	}

	@ParameterizedTest
	@ValueSource(strings = { "　", " ", "﻿" })
	@DisplayName("Java trim 이 제거하지 않는 전각 공백 · NBSP · BOM 만 입력하면 @Pattern 오류로 처리한다")
	void 유니코드공백만입력_Pattern(String blank) throws Exception {
		mockMvc.perform(addSample("name", blank)).andExpect(model().attributeErrorCount("sampleVO", 1))
				.andExpect(model().attributeHasFieldErrorCode("sampleVO", "name", "Pattern"));
	}

	@Test
	@DisplayName("문자열 파라미터는 앞뒤 공백을 제거해 바인딩한다 (web-sample EgovBindingInitializer 와 동일)")
	void 문자열trim_바인딩() throws Exception {
		MvcResult result = mockMvc.perform(post("/addSample.do").param("name", "  a b  ")
				.param("description", repeat('d', 201)).param("regUser", "u").param("useYn", "Y"))
				.andExpect(view().name("sample/egovSampleRegister")).andReturn();
		SampleVO sampleVO = (SampleVO) result.getModelAndView().getModel().get("sampleVO");
		assertThat(sampleVO.getName()).isEqualTo("a b");
	}

	@Test
	@DisplayName("HTMLTagFilter 변환으로 길어진 값은 길이 검증에 걸린다 (web-sample 과 동일)")
	void HTML태그필터_길이검증() throws Exception {
		// 화면 maxlength(50) 이내의 50자이지만 & 가 &amp; 로 바뀌어 54자가 된다.
		mockMvc.perform(addSample("name", repeat('x', 49) + "&")).andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrorCode("sampleVO", "name", "Size"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "/updateSample.do", "/deleteSample.do" })
	@DisplayName("없는 글을 수정/삭제하면 성공으로 처리하지 않는다")
	void 없는글_수정삭제(String path) throws Exception {
		mockMvc.perform(post(path).param("id", "NOPE").param("name", "n").param("description", "d")
				.param("regUser", "u").param("useYn", "Y")).andExpect(view().name("sample/egovSampleError"));
	}

}
