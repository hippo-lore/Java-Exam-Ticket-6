package model;

public class Leader {
    private String fullName;

    public Leader() {
        this("");
    }

    public Leader(String fullName) {
        setFullName(fullName);
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        if (fullName == null) {
            throw new IllegalArgumentException("ПІБ старости не може бути null.");
        }
        this.fullName = fullName;
    }
}
