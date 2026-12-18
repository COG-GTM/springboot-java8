package aero.shopvisit.controller;

public final class ExpectedReports {

    public static final String QUOTE_SUMMARY = "Shop visits: SV-24017:SV-24023:SV-24031:SV-24038"
            + " | Engine families: CFM56, GE90, GEnx, LEAP"
            + " | Visits in SV-2403x: SV-24031:SV-24038"
            + " | LLP workscopes: [SV-24023]"
            + " | Total quoted: USD 25,860,000"
            + " | Average TAT: 75.3 days";

    public static final String FINDINGS = "Inspection findings: HPT stage 1 blades eroded beyond limits, "
            + "Combustor liner cracking within repair limits, LPT stage 3 LLP at 92% of life, "
            + "Fan blade leading-edge nicks blended";

    public static final String TAT_CLOCK_PATTERN = "Shop clock now: \\d{4}-\\d{2}-\\d{2}T[\\d:.]+"
            + " \\| Quote valid until: \\d{4}-\\d{2}-\\d{2}T[\\d:.]+"
            + " \\| Prior-month quote cutoff: \\d{4}-\\d{2}-\\d{2}T[\\d:.]+"
            + " \\| Leap year: (true|false)"
            + " \\| Server zone: \\S+"
            + " \\| Shop floor time: \\d{4}-\\d{2}-\\d{2}T[\\d:.]+-0[45]:00\\[America/New_York\\]";

    private ExpectedReports() {
    }
}
