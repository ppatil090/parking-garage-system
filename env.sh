# Puts this project's Java and Node on the path for the current terminal only.
# Use: source env.sh
export JAVA_HOME="$(/usr/libexec/java_home -v 25)"
export PATH="$JAVA_HOME/bin:$HOME/.local/share/node-v26.15.1/bin:$PATH"
