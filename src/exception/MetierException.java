package exception;

public class MetierException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public MetierException(String message) {
        super(message);
    }
}
