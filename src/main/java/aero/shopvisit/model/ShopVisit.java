package aero.shopvisit.model;

/**
 * An engine shop visit and its workscope quote.
 */
public class ShopVisit {
    private String id;
    private String esn;
    private String engineModel;
    private String operator;
    private String workscope;
    private long quoteUsd;
    private int tatDays;

    public ShopVisit() {
    }

    public ShopVisit(String id, String esn, String engineModel, String operator, String workscope,
                     long quoteUsd, int tatDays) {
        this.id = id;
        this.esn = esn;
        this.engineModel = engineModel;
        this.operator = operator;
        this.workscope = workscope;
        this.quoteUsd = quoteUsd;
        this.tatDays = tatDays;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEsn() {
        return esn;
    }

    public void setEsn(String esn) {
        this.esn = esn;
    }

    public String getEngineModel() {
        return engineModel;
    }

    public void setEngineModel(String engineModel) {
        this.engineModel = engineModel;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getWorkscope() {
        return workscope;
    }

    public void setWorkscope(String workscope) {
        this.workscope = workscope;
    }

    public long getQuoteUsd() {
        return quoteUsd;
    }

    public void setQuoteUsd(long quoteUsd) {
        this.quoteUsd = quoteUsd;
    }

    public int getTatDays() {
        return tatDays;
    }

    public void setTatDays(int tatDays) {
        this.tatDays = tatDays;
    }
}
