# ZAP Scanning Report

ZAP by [Checkmarx](https://checkmarx.com/).


## Summary of Alerts

| Risk Level | Number of Alerts |
| --- | --- |
| High | 2 |
| Medium | 0 |
| Low | 0 |
| Informational | 3 |




## Insights

| Level | Reason | Site | Description | Statistic |
| --- | --- | --- | --- | --- |
| Medium | Exceeded High | http://host.docker.internal:8080 | Percentage of responses with status code 4xx | 91 % |
| Low | Exceeded High | http://host.docker.internal:8080 | Percentage of slow responses | 94 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of responses with status code 2xx | 8 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of endpoints with content type application/json | 100 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of endpoints with method GET | 56 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of endpoints with method POST | 16 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of endpoints with method PUT | 26 % |
| Info | Informational | http://host.docker.internal:8080 | Count of total endpoints | 67    |







## Alerts

| Name | Risk Level | Number of Instances |
| --- | --- | --- |
| Authentication Credentials Captured | High | 16 |
| SQL Injection | High | 1 |
| A Client Error response code was returned by the server | Informational | 67 |
| Authentication Request Identified | Informational | 1 |
| Non-Storable Content | Informational | Systemic |




## Alert Detail



### [ Authentication Credentials Captured ](https://www.zaproxy.org/docs/alerts/10105/)



##### High (Medium)

### Description

An insecure authentication mechanism is in use. This allows an attacker on the network access to the userid and password of the authenticated user. For Basic Authentication, the attacker must merely monitor the network traffic until a Basic Authentication request is received, and then base64 decode the username and password. For Digest Authentication, the attacker has access to the username, and possibly also the password, if the hash (including a nonce) can be successfully cracked, or if a Man-In-The-Middle attack is mounted.
The attacker eavesdrops on the network until an authentication has completed.

* URL: http://host.docker.internal:8080/api/course-units
  * Node Name: `http://host.docker.internal:8080/api/course-units`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[GET] [http://host.docker.internal:8080/api/course-units] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/health
  * Node Name: `http://host.docker.internal:8080/api/health`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[GET] [http://host.docker.internal:8080/api/health] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/me
  * Node Name: `http://host.docker.internal:8080/api/me`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[GET] [http://host.docker.internal:8080/api/me] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students%3Fq=ana&course=LEI
  * Node Name: `http://host.docker.internal:8080/api/students (course,q)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[GET] [http://host.docker.internal:8080/api/students?q=ana&course=LEI] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students/1
  * Node Name: `http://host.docker.internal:8080/api/students/1`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[GET] [http://host.docker.internal:8080/api/students/1] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students/1/records
  * Node Name: `http://host.docker.internal:8080/api/students/1/records`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[GET] [http://host.docker.internal:8080/api/students/1/records] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students/1/self-assessment
  * Node Name: `http://host.docker.internal:8080/api/students/1/self-assessment`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[GET] [http://host.docker.internal:8080/api/students/1/self-assessment] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students/1/tests
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[GET] [http://host.docker.internal:8080/api/students/1/tests] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students
  * Node Name: `http://host.docker.internal:8080/api/students ()({number,name,email,course,curricularYear})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[POST] [http://host.docker.internal:8080/api/students] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students/1/records
  * Node Name: `http://host.docker.internal:8080/api/students/1/records ()({courseUnitCode,grade,academicYear,semester})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[POST] [http://host.docker.internal:8080/api/students/1/records] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[POST] [http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/users
  * Node Name: `http://host.docker.internal:8080/api/users ()({username,password,role,studentId})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[POST] [http://host.docker.internal:8080/api/users] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students/1
  * Node Name: `http://host.docker.internal:8080/api/students/1 ()({number,name,email,course,curricularYear})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[PUT] [http://host.docker.internal:8080/api/students/1] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students/1/self-assessment
  * Node Name: `http://host.docker.internal:8080/api/students/1/self-assessment ()({programming,mathematics,databases,softwareEngineering})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[PUT] [http://host.docker.internal:8080/api/students/1/self-assessment] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/answer
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/answer ()({position,answer})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[PUT] [http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/answer] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/code
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/code ()({position,code})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: `[PUT] [http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/code] uses insecure authentication mechanism [Basic], revealing username [admin] and password [********].`


Instances: 16

### Solution

Use HTTPS, and use a secure authentication mechanism that does not transmit the userid or password in an un-encrypted fashion. In particular, avoid use of the Basic Authentication mechanism, since this trivial obfuscation mechanism is easily broken.

### Reference


* [ https://owasp.org/www-community/attacks/Brute_force_attack ](https://owasp.org/www-community/attacks/Brute_force_attack)
* [ https://en.wikipedia.org/wiki/Digest_access_authentication ](https://en.wikipedia.org/wiki/Digest_access_authentication)


#### CWE Id: [ 287 ](https://cwe.mitre.org/data/definitions/287.html)


#### WASC Id: 1

#### Source ID: 3

### [ SQL Injection ](https://www.zaproxy.org/docs/alerts/40018/)



##### High (Medium)

### Description

SQL injection may be possible.

* URL: http://host.docker.internal:8080/api/students
  * Node Name: `http://host.docker.internal:8080/api/students ()({number,name,email,course,curricularYear})`
  * Method: `POST`
  * Parameter: `number`
  * Attack: `90003-2`
  * Evidence: ``
  * Other Info: `The original page results were successfully replicated using the expression [90003-2] as the parameter value
The parameter value being modified was stripped from the HTML output for the purposes of the comparison.`


Instances: 1

### Solution

Do not trust client side input, even if there is client side validation in place.
In general, type check all data on the server side.
If the application uses JDBC, use PreparedStatement or CallableStatement, with parameters passed by '?'
If the application uses ASP, use ADO Command Objects with strong type checking and parameterized queries.
If database Stored Procedures can be used, use them.
Do *not* concatenate strings into queries in the stored procedure, or use 'exec', 'exec immediate', or equivalent functionality!
Do not create dynamic SQL queries using simple string concatenation.
Escape all data received from the client.
Apply an 'allow list' of allowed characters, or a 'deny list' of disallowed characters in user input.
Apply the principle of least privilege by using the least privileged database user possible.
In particular, avoid using the 'sa' or 'db-owner' database users. This does not eliminate SQL injection, but minimizes its impact.
Grant the minimum database access that is necessary for the application.

### Reference


* [ https://cheatsheetseries.owasp.org/cheatsheets/SQL_Injection_Prevention_Cheat_Sheet.html ](https://cheatsheetseries.owasp.org/cheatsheets/SQL_Injection_Prevention_Cheat_Sheet.html)


#### CWE Id: [ 89 ](https://cwe.mitre.org/data/definitions/89.html)


#### WASC Id: 19

#### Source ID: 1

### [ A Client Error response code was returned by the server ](https://www.zaproxy.org/docs/alerts/100000/)



##### Informational (High)

### Description

A response code of 400 was returned by the server.
This may indicate that the application is failing to handle unexpected input correctly.
Raised by the 'Alert on HTTP Response Code Error' script

* URL: http://host.docker.internal:8080
  * Node Name: `http://host.docker.internal:8080`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/
  * Node Name: `http://host.docker.internal:8080/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/7848643223004168837
  * Node Name: `http://host.docker.internal:8080/7848643223004168837`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api
  * Node Name: `http://host.docker.internal:8080/api`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/
  * Node Name: `http://host.docker.internal:8080/api/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/866491674864980990
  * Node Name: `http://host.docker.internal:8080/api/866491674864980990`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/course-units/
  * Node Name: `http://host.docker.internal:8080/api/course-units/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts/
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts/1
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts/1`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts/1/
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts/1/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts/1/2710641162003717603
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts/1/2710641162003717603`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts/1/actuator/health
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts/1/actuator/health`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts/165779326002913628
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts/165779326002913628`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/health/
  * Node Name: `http://host.docker.internal:8080/api/health/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/me/
  * Node Name: `http://host.docker.internal:8080/api/me/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students%3F=&course=LEI
  * Node Name: `http://host.docker.internal:8080/api/students (course)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students%3Fq=ana&=
  * Node Name: `http://host.docker.internal:8080/api/students (q)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/
  * Node Name: `http://host.docker.internal:8080/api/students/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/
  * Node Name: `http://host.docker.internal:8080/api/students/1/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/3808842242423037176
  * Node Name: `http://host.docker.internal:8080/api/students/1/3808842242423037176`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/profile/
  * Node Name: `http://host.docker.internal:8080/api/students/1/profile/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/records/
  * Node Name: `http://host.docker.internal:8080/api/students/1/records/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/self-assessment/
  * Node Name: `http://host.docker.internal:8080/api/students/1/self-assessment/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `403`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/3196125992792505716
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/3196125992792505716`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `403`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/8227124908853001925
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/8227124908853001925`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/3605191731016927061
  * Node Name: `http://host.docker.internal:8080/api/students/3605191731016927061`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts ()({name,courseUnitCode,studentIds:[]})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts ()({name,courseUnitCode,studentIds:[{}]})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts ()({name,courseUnitCode,studentIds:[{}]})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `403`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts/
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts/ ()({name,courseUnitCode,studentIds:[{}]})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students
  * Node Name: `http://host.docker.internal:8080/api/students ()({number,name,email,course,curricularYear})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students
  * Node Name: `http://host.docker.internal:8080/api/students ()({number,name,email,course,curricularYear})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `409`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/
  * Node Name: `http://host.docker.internal:8080/api/students/ ()({number,name,email,course,curricularYear})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/records
  * Node Name: `http://host.docker.internal:8080/api/students/1/records ()({courseUnitCode,grade,academicYear,semester})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/records
  * Node Name: `http://host.docker.internal:8080/api/students/1/records ()({courseUnitCode,grade,academicYear,semester})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/records
  * Node Name: `http://host.docker.internal:8080/api/students/1/records ()({courseUnitCode,grade,academicYear,semester})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `409`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/records/
  * Node Name: `http://host.docker.internal:8080/api/students/1/records/ ()({courseUnitCode,grade,academicYear,semester})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `403`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/users
  * Node Name: `http://host.docker.internal:8080/api/users ()({username,password,role,studentId})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/users
  * Node Name: `http://host.docker.internal:8080/api/users ()({username,password,role,studentId})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `409`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/users/
  * Node Name: `http://host.docker.internal:8080/api/users/ ()({username,password,role,studentId})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts/1/students
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts/1/students ()({studentIds:[]})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts/1/students
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts/1/students ()({studentIds:[{}]})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `403`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/grouping-contexts/1/students/
  * Node Name: `http://host.docker.internal:8080/api/grouping-contexts/1/students/ ()({studentIds:[{}]})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1
  * Node Name: `http://host.docker.internal:8080/api/students/1 ()({number,name,email,course,curricularYear})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1
  * Node Name: `http://host.docker.internal:8080/api/students/1 ()({number,name,email,course,curricularYear})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `409`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/
  * Node Name: `http://host.docker.internal:8080/api/students/1/ ()({number,name,email,course,curricularYear})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/self-assessment
  * Node Name: `http://host.docker.internal:8080/api/students/1/self-assessment ()({programming,mathematics,databases,softwareEngineering})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/self-assessment
  * Node Name: `http://host.docker.internal:8080/api/students/1/self-assessment ()({programming,mathematics,databases,softwareEngineering})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `403`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/self-assessment/
  * Node Name: `http://host.docker.internal:8080/api/students/1/self-assessment/ ()({programming,mathematics,databases,softwareEngineering})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/answer
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/answer ()({position,answer})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/answer
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/answer ()({position,answer})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `403`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/answer/
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/answer/ ()({position,answer})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/code
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/code ()({position,code})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/code/
  * Node Name: `http://host.docker.internal:8080/api/students/1/tests/PROGRAMMING/code/ ()({position,code})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/computeMetadata/v1/
  * Node Name: `http://host.docker.internal:8080/computeMetadata/v1/ ()({studentIds:[{}]})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/latest/meta-data/
  * Node Name: `http://host.docker.internal:8080/latest/meta-data/ ()({studentIds:[{}]})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/metadata/instance
  * Node Name: `http://host.docker.internal:8080/metadata/instance ()({studentIds:[{}]})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/metadata/v1
  * Node Name: `http://host.docker.internal:8080/metadata/v1 ()({studentIds:[{}]})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/opc/v1/instance/
  * Node Name: `http://host.docker.internal:8080/opc/v1/instance/ ()({studentIds:[{}]})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/opc/v2/instance/
  * Node Name: `http://host.docker.internal:8080/opc/v2/instance/ ()({studentIds:[{}]})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8080/openstack/latest/meta_data.json
  * Node Name: `http://host.docker.internal:8080/openstack/latest/meta_data.json ()({studentIds:[{}]})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``


Instances: 67

### Solution



### Reference



#### CWE Id: [ 388 ](https://cwe.mitre.org/data/definitions/388.html)


#### WASC Id: 20

#### Source ID: 4

### [ Authentication Request Identified ](https://www.zaproxy.org/docs/alerts/10111/)



##### Informational (Low)

### Description

The given request has been identified as an authentication request. The 'Other Info' field contains a set of key=value lines which identify any relevant fields. If the request is in a context which has an Authentication Method set to "Auto-Detect" then this rule will change the authentication to match the request identified.

* URL: http://host.docker.internal:8080/api/users
  * Node Name: `http://host.docker.internal:8080/api/users ()({username,password,role,studentId})`
  * Method: `POST`
  * Parameter: `username`
  * Attack: ``
  * Evidence: `password`
  * Other Info: `userParam=username
userValue=ana
passwordParam=password`


Instances: 1

### Solution

This is an informational alert rather than a vulnerability and so there is nothing to fix.

### Reference


* [ https://www.zaproxy.org/docs/desktop/addons/authentication-helper/auth-req-id/ ](https://www.zaproxy.org/docs/desktop/addons/authentication-helper/auth-req-id/)



#### Source ID: 3

### [ Non-Storable Content ](https://www.zaproxy.org/docs/alerts/10049/)



##### Informational (Medium)

### Description

The response contents are not storable by caching components such as proxy servers. If the response does not contain sensitive, personal or user-specific information, it may benefit from being stored and cached, to improve performance.

* URL: http://host.docker.internal:8080/api/course-units
  * Node Name: `http://host.docker.internal:8080/api/course-units`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/health
  * Node Name: `http://host.docker.internal:8080/api/health`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students%3Fq=ana&course=LEI
  * Node Name: `http://host.docker.internal:8080/api/students (course,q)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/users
  * Node Name: `http://host.docker.internal:8080/api/users ()({username,password,role,studentId})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8080/api/students/1
  * Node Name: `http://host.docker.internal:8080/api/students/1 ()({number,name,email,course,curricularYear})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `PUT `
  * Other Info: ``

Instances: Systemic


### Solution

The content may be marked as storable by ensuring that the following conditions are satisfied:
The request method must be understood by the cache and defined as being cacheable ("GET", "HEAD", and "POST" are currently defined as cacheable)
The response status code must be understood by the cache (one of the 1XX, 2XX, 3XX, 4XX, or 5XX response classes are generally understood)
The "no-store" cache directive must not appear in the request or response header fields
For caching by "shared" caches such as "proxy" caches, the "private" response directive must not appear in the response
For caching by "shared" caches such as "proxy" caches, the "Authorization" header field must not appear in the request, unless the response explicitly allows it (using one of the "must-revalidate", "public", or "s-maxage" Cache-Control response directives)
In addition to the conditions above, at least one of the following conditions must also be satisfied by the response:
It must contain an "Expires" header field
It must contain a "max-age" response directive
For "shared" caches such as "proxy" caches, it must contain a "s-maxage" response directive
It must contain a "Cache Control Extension" that allows it to be cached
It must have a status code that is defined as cacheable by default (200, 203, 204, 206, 300, 301, 404, 405, 410, 414, 501).

### Reference


* [ https://datatracker.ietf.org/doc/html/rfc7234 ](https://datatracker.ietf.org/doc/html/rfc7234)
* [ https://datatracker.ietf.org/doc/html/rfc7231 ](https://datatracker.ietf.org/doc/html/rfc7231)
* [ https://www.w3.org/Protocols/rfc2616/rfc2616-sec13.html ](https://www.w3.org/Protocols/rfc2616/rfc2616-sec13.html)


#### CWE Id: [ 524 ](https://cwe.mitre.org/data/definitions/524.html)


#### WASC Id: 13

#### Source ID: 3


