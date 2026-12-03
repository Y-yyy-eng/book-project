package edu.campus.menu.auth.Exception;

import edu.campus.menu.auth.common.Errorcode;
import lombok.Getter;

@Getter
public class BusinssException extends RuntimeException
{
   private final Errorcode errorcode;
   public BusinssException(Errorcode errorcode)
   {
       super(errorcode.getMsg());
       this.errorcode=errorcode;
   }
}

