package org.zerock.mallapi.service;

import java.util.LinkedHashMap;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;
import org.zerock.mallapi.domain.Member;
import org.zerock.mallapi.domain.MemberRole;
import org.zerock.mallapi.dto.MemberDTO;
import org.zerock.mallapi.dto.MemberModifyDTO;
import org.zerock.mallapi.repository.MemberRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@Service
@RequiredArgsConstructor
@Log4j2
public class MemberServiceImpl implements MemberService {

  private final MemberRepository memberRepository;

  private final PasswordEncoder passwordEncoder;

  @Value("${google.client.id}")
  private String googleId;

  @Value("${google.client.secret}")
  private String googleSecret;

  // 네이버도 있다면 같이 넣어두면 좋겠죠?
  @Value("${naver.client.id}")
  private String naverId;

  @Value("${naver.client.secret}")
  private String naverSecret;

  @Override
  public MemberDTO getKakaoMember(String accessToken) {

    String email = getEmailFromKakaoAccessToken(accessToken);

    log.info("email: " + email);

    Optional<Member> result = memberRepository.findById(email);

    // 기존의 회원
    if (result.isPresent()) {

      MemberDTO memberDTO = entityToDTO(result.get());

      return memberDTO;

    }

    // 회원이 아니었다면
    // 닉네임은 '소셜회원'으로
    // 패스워드는 임의로 생성
    Member socialMember = makeSocialMember(email);
    memberRepository.save(socialMember);

    MemberDTO memberDTO = entityToDTO(socialMember);

    return memberDTO;

  }

  private String getEmailFromKakaoAccessToken(String accessToken) {

    String kakaoGetUserURL = "https://kapi.kakao.com/v2/user/me";

    if (accessToken == null) {
      throw new RuntimeException("Access Token is null");
    }
    RestTemplate restTemplate = new RestTemplate();

    HttpHeaders headers = new HttpHeaders();
    headers.add("Authorization", "Bearer " + accessToken);
    headers.add("Content-Type", "application/x-www-form-urlencoded");
    HttpEntity<String> entity = new HttpEntity<>(headers);

    UriComponents uriBuilder = UriComponentsBuilder.fromHttpUrl(kakaoGetUserURL).build();

    ResponseEntity<LinkedHashMap> response = restTemplate.exchange(
        uriBuilder.toString(),
        HttpMethod.GET,
        entity,
        LinkedHashMap.class);

    log.info(response);

    LinkedHashMap<String, LinkedHashMap> bodyMap = response.getBody();

    log.info("------------------------------------");
    log.info(bodyMap);

    // LinkedHashMap<String, String> kakaoAccount = bodyMap.get("kakao_account");

    // log.info("kakaoAccount: " + kakaoAccount);

    // return kakaoAccount.get("email");
    // 이메일 대신 카카오 고유 ID로 가짜 이메일 생성
    String kakaoId = String.valueOf(bodyMap.get("id"));
    log.info("kakaoId: " + kakaoId);
    return kakaoId + "@kakao.com";

  }

  private Member makeSocialMember(String email) {

    String tempPassword = makeTempPassword();

    log.info("tempPassword: " + tempPassword);

    String nickname = "소셜회원";

    Member member = Member.builder()
        .email(email)
        .pw(passwordEncoder.encode(tempPassword))
        .nickname(nickname)
        .social(true)
        .build();

    member.addRole(MemberRole.USER);

    return member;

  }

  private String makeTempPassword() {

    StringBuffer buffer = new StringBuffer();

    for (int i = 0; i < 10; i++) {
      buffer.append((char) ((int) (Math.random() * 55) + 65));
    }
    return buffer.toString();
  }

  @Override
  public MemberDTO getNaverMember(String code, String state) {
    String email = getEmailFromNaverCode(code, state);
    log.info("naver email: " + email);

    Optional<Member> result = memberRepository.findById(email);

    if (result.isPresent()) {
      return entityToDTO(result.get());
    }

    Member socialMember = makeSocialMember(email);
    memberRepository.save(socialMember);

    return entityToDTO(socialMember);
  }

  private String getEmailFromNaverCode(String code, String state) {
    String tokenUrl = "https://nid.naver.com/oauth2.0/token";

    RestTemplate restTemplate = new RestTemplate();
    HttpHeaders tokenHeaders = new HttpHeaders();
    tokenHeaders.add("Content-Type", "application/x-www-form-urlencoded");

    UriComponents tokenUri = UriComponentsBuilder.fromHttpUrl(tokenUrl)
        .queryParam("grant_type", "authorization_code")
        .queryParam("client_id", naverId)
        .queryParam("client_secret", naverSecret)
        .queryParam("code", code)
        .queryParam("state", state)
        .build();

    HttpEntity<String> tokenEntity = new HttpEntity<>(tokenHeaders);
    ResponseEntity<LinkedHashMap> tokenResponse = restTemplate.exchange(
        tokenUri.toString(), HttpMethod.GET, tokenEntity, LinkedHashMap.class);

    String accessToken = (String) tokenResponse.getBody().get("access_token");

    HttpHeaders userHeaders = new HttpHeaders();
    userHeaders.add("Authorization", "Bearer " + accessToken);
    HttpEntity<String> userEntity = new HttpEntity<>(userHeaders);

    ResponseEntity<LinkedHashMap> userResponse = restTemplate.exchange(
        "https://openapi.naver.com/v1/nid/me", HttpMethod.GET, userEntity, LinkedHashMap.class);

    LinkedHashMap<String, Object> responseBody = userResponse.getBody();
    LinkedHashMap<String, String> naverUser = (LinkedHashMap<String, String>) responseBody.get("response");
    log.info("naverUser: " + naverUser);

    String email = naverUser.get("email");
    if (email == null || email.isEmpty()) {
      email = naverUser.get("id") + "@naver.com";
    }

    return email;
  }

  @Override
  public MemberDTO getGoogleMember(String code) {
    String email = getEmailFromGoogleCode(code);
    log.info("google email: " + email);

    Optional<Member> result = memberRepository.findById(email);

    if (result.isPresent()) {
      return entityToDTO(result.get());
    }

    Member socialMember = makeSocialMember(email);
    memberRepository.save(socialMember);

    return entityToDTO(socialMember);
  }

  private String getEmailFromGoogleCode(String code) {
    String tokenUrl = "https://oauth2.googleapis.com/token";

    RestTemplate restTemplate = new RestTemplate();
    HttpHeaders tokenHeaders = new HttpHeaders();
    tokenHeaders.add("Content-Type", "application/x-www-form-urlencoded");

    UriComponents tokenUri = UriComponentsBuilder.fromHttpUrl(tokenUrl)
        .queryParam("grant_type", "authorization_code")
        .queryParam("client_id", googleId) // ⚠️ 직접 입력!
        .queryParam("client_secret", googleSecret) // ⚠️ 직접 입력!
        .queryParam("redirect_uri", "http://localhost:3000/member/google")
        .queryParam("code", code)
        .build();

    HttpEntity<String> tokenEntity = new HttpEntity<>(tokenHeaders);
    ResponseEntity<LinkedHashMap> tokenResponse = restTemplate.exchange(
        tokenUri.toString(), HttpMethod.POST, tokenEntity, LinkedHashMap.class);

    String accessToken = (String) tokenResponse.getBody().get("access_token");

    HttpHeaders userHeaders = new HttpHeaders();
    userHeaders.add("Authorization", "Bearer " + accessToken);
    HttpEntity<String> userEntity = new HttpEntity<>(userHeaders);

    ResponseEntity<LinkedHashMap> userResponse = restTemplate.exchange(
        "https://www.googleapis.com/oauth2/v2/userinfo", HttpMethod.GET, userEntity, LinkedHashMap.class);

    LinkedHashMap<String, Object> responseBody = userResponse.getBody();
    log.info("googleUser: " + responseBody);

    String email = (String) responseBody.get("email");
    if (email == null || email.isEmpty()) {
      email = responseBody.get("id") + "@google.com";
    }

    return email;
  }

  @Override
  public void modifyMember(MemberModifyDTO memberModifyDTO) {

    Optional<Member> result = memberRepository.findById(memberModifyDTO.getEmail());

    Member member = result.orElseThrow();

    member.changePw(passwordEncoder.encode(memberModifyDTO.getPw()));
    member.changeSocial(false);
    member.changeNickname(memberModifyDTO.getNickname());

    memberRepository.save(member);

  }

}
