package soot.jimple.infoflow.resources.controls;

import soot.jimple.infoflow.sourcesSinks.definitions.*;
import soot.jimple.infoflow.sourcesSinks.definitions.MethodSourceSinkDefinition.CallType;

import java.util.Collections;

/**
 * A password field in a Java Swing application
 * 
 * @author Steven Arzt
 *
 */
public class SwingPasswordField extends JavaSwingLayoutControl {

	protected final static ISourceSinkDefinition UI_PASSWORD_SOURCE_DEF;

	static {
		UI_PASSWORD_SOURCE_DEF = new MethodSourceSinkDefinition(null, null,
				Collections.singleton(AccessPathTuple.fromPathElements("javax.swing.JPasswordField",
						Collections.singletonList("content"), Collections.singletonList("java.lang.String"),
						SourceSinkType.Source)),
				CallType.MethodCall);

		UI_PASSWORD_SOURCE_DEF.setCategory(new ISourceSinkCategory() {

			@Override
			public String getHumanReadableDescription() {
				return "Password Input";
			}

			@Override
			public String toString() {
				return "Password Input";
			}

			@Override
			public String getID() {
				return "PASSWORD";
			}

		});
	}

	@Override
	public boolean isSensitive() {
		// Passwords are always sensitive
		return true;
	}

	@Override
	public ISourceSinkDefinition getSourceDefinition() {
		return UI_PASSWORD_SOURCE_DEF;
	}

}
