package com.application;

// keeps track of which ga generation the user is currently viewing
public class GenerationNavigator {
    private int size = 0;
    private int index = -1;

    // updates the number of available generations
    public void setSize(int size) {
        if(size < 0)
            throw new IllegalArgumentException("Size must be greater than or equal to 0");

        this.size = size;

        if(size == 0)
            index = -1;
        else if(index < 0 || index >= size)
            index = size - 1;
    }

    // updates the number of available generations and jumps to last
    public void setSizeAndShowLatest(int size) {
        setSize(size);
        last();
    }

    public void clear() {
        size = 0;
        index = -1;
    }

    public int getSize() {
        return size;
    }

    public int getIndex() {
        return index;
    }

    public boolean isEmpty() {
        return size ==0;
    }

    public boolean hasPrevious() {
        return index > 0;
    }

    public boolean hasNext() {
        return index >= 0 && index < size - 1;
    }

    public int first() {
        return goTo(0);
    }

    public int previous() {
        return goTo(index - 1);
    }

    public int next() {
        return goTo(index + 1);
    }

    public int last() {
        return goTo(size - 1);
    }

    // returns a clamped index
    /// @return selected index or -1 if size is 0
    public int goTo(int newIndex) {
        if(size == 0)
            index = -1;
        else
            index = Math.clamp(newIndex, 0, size - 1);

        return index;
    }
}
