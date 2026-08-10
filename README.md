# SAP Integration Console

Spring Boot + HTML/CSS/jQuery 기반 SAP OData/RFC 테스트 콘솔입니다.


## 실행 전 필수: SAP JCo 파일 추가

SAP JCo는 SAP 라이선스 파일이라 프로젝트에 포함하지 않았습니다.
아래 파일을 직접 다운로드 후 `backend/libs/`에 넣어야 합니다.

Docker Desktop으로 실행할 경우 Linux용 SAP JCo SDK 파일이 필요합니다.

```text
backend/libs/sapjco3.jar
backend/libs/libsapjco3.so
```

Windows 로컬에서 직접 실행할 경우 Windows용 파일이 필요합니다.

```text
backend/libs/sapjco3.jar
backend/libs/sapjco3.dll
```

## SAP 접속 정보 수정

```text
backend/src/main/resources/application.yml
```

비밀번호에 `#`가 있으면 반드시 따옴표로 감싸야 합니다.

```yaml
password: "ABAPtr2023#00"
```

## Docker 실행

ABAP Trial 컨테이너가 먼저 떠 있어야 합니다.

```powershell
docker start -ai a4h
```

다른 PowerShell에서:

```powershell
docker compose up --build
```

접속:

```text
http://localhost:8080
```
