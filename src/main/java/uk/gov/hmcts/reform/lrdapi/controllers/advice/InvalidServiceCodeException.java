package uk.gov.hmcts.reform.lrdapi.controllers.advice;

public class InvalidServiceCodeException extends RuntimeException {

    public InvalidServiceCodeException(String message) {
        super(message);
    }
}
