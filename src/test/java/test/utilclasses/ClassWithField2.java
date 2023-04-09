/*******************************************************************************
 * Copyright (c) 2012 Secure Software Engineering Group at EC SPRIDE.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the GNU Lesser Public License v2.1
 * which accompanies this distribution, and is available at
 * http://www.gnu.org/licenses/old-licenses/gpl-2.0.html
 * 
 * Contributors: Christian Fritz, Steven Arzt, Siegfried Rasthofer, Eric
 * Bodden, and others.
 ******************************************************************************/
package test.utilclasses;

import test.android.ConnectionManager;

public class ClassWithField2 extends ClassWithField {
	
	public ClassWithField2(String s){
		super(s);
	}

	public void taintIt(){
		ConnectionManager cm = new ConnectionManager();
		cm.publish(field);
	}
}
