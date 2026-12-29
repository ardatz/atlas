package atlas;

public interface AtlasRecipeBookHook {
    void atlas$configureLayout(int containerImageWidth, int gap, boolean narrow);

    boolean atlas$isLayoutNarrow();
}
