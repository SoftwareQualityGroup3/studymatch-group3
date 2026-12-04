package pt.studymatch.exception;

public class GroupGenerationNotFoundException extends RuntimeException {

    public GroupGenerationNotFoundException(Long id) {
        super("Group generation with id " + id + " was not found");
    }
}
