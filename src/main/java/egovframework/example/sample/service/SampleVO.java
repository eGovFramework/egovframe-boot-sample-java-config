/*
 * Copyright (c) 2009-2026 MOIS (MINISTRY OF THE INTERIOR AND SAFETY).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package egovframework.example.sample.service;

import java.io.Serializable;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.egovframe.rte.ptl.reactive.validation.EgovNullCheck;

import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/**
 * 게시판 VO (검색 · 페이징 조건 + 게시글 정보)
 *
 * @Modification Information
 *  수정일      수정자  수정내용
 *  ----------  ------  ----------------------------------------
 *  2009.03.16          최초생성
 *  2026.10.27          SampleDefaultVO 통합
 *  2026.11.09          공백 문자만 입력한 값 검증 추가 (화면 EgovValidation.js required 와 일치)
 *
 * @author 개발프레임워크 실행환경 개발팀
 * @since 2009.03.16
 * @version 1.0
 */
@Getter
@Setter
public class SampleVO implements Serializable {

	private static final long serialVersionUID = -858838578081269359L;

	/**
	 * 공백 문자만으로 된 값을 거부하는 정규식 (빈 값 · null 은 @EgovNullCheck 가 처리하므로 여기서는 통과)
	 * 공백 문자 집합은 화면 검증(EgovValidation.js required 규칙의 JavaScript String.trim)과 같다.
	 * (탭 · 줄바꿈 · 반각/전각 공백 · NBSP · 유니코드 공백 · BOM)
	 * 반각 공백 · 탭 · 줄바꿈만 입력하면 EgovBindingInitializer 의 trim 으로 빈 값이 되어 @EgovNullCheck 에서 걸리고,
	 * Java trim 이 제거하지 않는 전각 공백(U+3000) · NBSP 등은 이 정규식에서 걸린다. (오류 메시지는 같음)
	 */
	private static final String NOT_ONLY_WHITESPACE =
			"(?s)(?:|.*[^\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF].*)";

	/** 검색조건 */
	private String searchCondition = "";

	/** 검색어 */
	private String searchKeyword = "";

	/** 검색 사용여부 */
	private String searchUseYn = "";

	/** 현재 페이지 */
	private int pageIndex = 1;

	/** 페이지당 표시 건수 */
	private Integer pageUnit;

	/** 페이지 번호 표시 개수 */
	private Integer pageSize;

	/** 조회 시작 행 (OFFSET) */
	private int firstIndex = 1;

	/** 조회 끝 행 */
	private int lastIndex = 1;

	/** 페이지당 조회 행 수 */
	private int recordCountPerPage = 10;

	/** 아이디 */
	private String id;

	/** 이름 */
	@EgovNullCheck(message="{confirm.required.name}")
	@Pattern(regexp = NOT_ONLY_WHITESPACE, message = "{confirm.required.name}")
	@Size(max = 50, message = "{confirm.maxlength.name}")
	private String name;

	/** 내용 */
	@EgovNullCheck(message="{confirm.required.description}")
	@Pattern(regexp = NOT_ONLY_WHITESPACE, message = "{confirm.required.description}")
	@Size(max = 200, message = "{confirm.maxlength.description}")
	private String description;

	/** 사용여부 */
	@Pattern(regexp = "[YN]", message = "{confirm.invalid.useYn}")
	private String useYn;

	/** 등록자 */
	@EgovNullCheck(message="{confirm.required.user}")
	@Pattern(regexp = NOT_ONLY_WHITESPACE, message = "{confirm.required.user}")
	@Size(max = 10, message = "{confirm.maxlength.user}")
	private String regUser;

	@Override
	public String toString() {
		return ToStringBuilder.reflectionToString(this);
	}

}
