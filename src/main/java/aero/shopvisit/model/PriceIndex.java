package aero.shopvisit.model;

/**
 * Material price index published by the parts catalogue feed and fetched once at startup.
 */
public class PriceIndex {
    private String type;
    private PriceIndexEntry value;

    public PriceIndex() {
    }

    @Override
    public String toString() {
        return "PriceIndex{" +
                "type='" + type + '\'' +
                ", value=" + value +
                '}';
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public PriceIndexEntry getValue() {
        return value;
    }

    public void setValue(PriceIndexEntry value) {
        this.value = value;
    }
}
