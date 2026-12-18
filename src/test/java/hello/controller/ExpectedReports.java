package hello.controller;

public final class ExpectedReports {

    public static final String STRING_OPERATION_BODY = "Joining All String ID's with JOIN method: spring:java:javascript"
            + "-------------Get all ID characters, select distict and sort with ID=   :acgijnprstv"
            + "-------------Split All Id With Colon,Select ID With \"Java\" Keyword, Then Sort Then Join java:javascript"
            + "-------------Return All ID having character 'g' in it:  [spring]";

    public static final String DATETIME_PATTERN = "Greetings from Spring Boot! ----------------------"
            + "Datetime now is \\d{4}-\\d{2}-\\d{2}T[\\d:.]+----------------------"
            + "Datetime tomorrow will be \\d{4}-\\d{2}-\\d{2}T[\\d:.]+----------------------"
            + "Datetime of previous month was \\d{4}-\\d{2}-\\d{2}T[\\d:.]+----------------------"
            + "Is this a leap year \\?  (true|false)----------------------"
            + "Default system zone id   \\S+-------------------"
            + "Time in California: \\d{4}-\\d{2}-\\d{2}T[\\d:.]+-0[56]:00\\[Canada/Central\\]";

    private ExpectedReports() {
    }
}
