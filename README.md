# unsup-launcher
This projects purpose is a jar, that is launched as a javaagent, and allows updating unsup (https://git.sleeping.town/exa/unsup) itself, from a previous unsup run.

## what it does
On launch, it checks for a unsup.jar.new file next to itself, and if that file exists it deletes any old unsup jars (unsup.jar & unsup.jar.old), copies the unsup.new.jar to unsup.jar and launches unsup itself.
