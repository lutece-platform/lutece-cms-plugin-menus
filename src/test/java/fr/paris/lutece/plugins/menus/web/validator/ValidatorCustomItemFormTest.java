/*
 * Copyright (c) 2002-2025, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.menus.web.validator;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.menus.business.CustomMenuItem;
import fr.paris.lutece.test.LuteceTestCase;

/**
 * Tests the validation of a menu item, kept in the back office session until its errors are displayed.
 */
public class ValidatorCustomItemFormTest extends LuteceTestCase
{
	/**
	 * The errors of a refused item can be read by another instance.
	 *
	 * @throws Exception
	 *             if the validator can not be written or read
	 */
	@Test
	void testSerializationWithErrors( ) throws Exception
	{
		ValidatorCustomItemForm validator = new ValidatorCustomItemForm( );
		assertFalse( validator.isValid( new CustomMenuItem( ), Locale.ENGLISH ) );
		assertFalse( validator.getListErrors( ).isEmpty( ) );

		ByteArrayOutputStream out = new ByteArrayOutputStream( );
		try ( ObjectOutputStream oos = new ObjectOutputStream( out ) )
		{
			oos.writeObject( validator );
		}
		try ( ObjectInputStream ois = new ObjectInputStream( new ByteArrayInputStream( out.toByteArray( ) ) ) )
		{
			ValidatorCustomItemForm copy = (ValidatorCustomItemForm) ois.readObject( );
			assertEquals( validator.getListErrors( ).size( ), copy.getListErrors( ).size( ) );
			assertEquals( validator.getListErrors( ).get( 0 ).getMessage( ), copy.getListErrors( ).get( 0 ).getMessage( ) );
		}
	}
}
