package edu.campus.menu.book.Exception;

import edu.campus.menu.book.common.Errorcode;
import lombok.Getter;

@Getter
public class BusinssException extends RuntimeException
{
    private final Errorcode errorcode;

    public BusinssException(Errorcode errorcode)
    {
        super(errorcode.getMessage());
        this.errorcode=errorcode;
    }
}
