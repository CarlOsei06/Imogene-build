JAVAC = javac
JAVA = java

SRC_DIR = src
BIN_DIR = bin
TEST_BIN_DIR = bin-test
MAIN_CLASS = com.application.Application
BACKEND_CLASS = com.backend.BackendApplication

# Find all .java files recursively
SOURCES := $(shell find $(SRC_DIR) -name "*.java")
TEST_SOURCES := $(shell find test -name "*.java")

# Default target
all:
	@mkdir -p $(BIN_DIR)
	$(JAVAC) -d $(BIN_DIR) $(SOURCES)

run: all
	$(JAVA) -cp $(BIN_DIR) $(MAIN_CLASS)

backend: all
	$(JAVA) -cp $(BIN_DIR) $(BACKEND_CLASS)

test:
	@mkdir -p $(TEST_BIN_DIR)
	$(JAVAC) -d $(TEST_BIN_DIR) $(SOURCES) $(TEST_SOURCES)
	$(JAVA) -Djava.awt.headless=true -cp $(TEST_BIN_DIR) UnitTestRunner

clean:
	rm -rf $(BIN_DIR)
	rm -rf $(TEST_BIN_DIR)

.PHONY: all run backend test clean
